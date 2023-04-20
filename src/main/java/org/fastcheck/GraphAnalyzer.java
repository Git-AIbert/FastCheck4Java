package org.fastcheck;

import org.fastcheck.bool.*;
import org.fastcheck.sourceSink.EasyTaintConfig;
import org.fastcheck.util.BDDExpr;
import org.fastcheck.util.Pair;
import org.fastcheck.vfg.SinkLikeNode;
import org.fastcheck.vfg.VFGNode;
import org.fastcheck.vfg.VFGraph;
import soot.*;
import soot.jimple.Stmt;
import soot.jimple.SwitchStmt;

import java.util.*;

public class GraphAnalyzer {
    VFGraph graph;

    int[] counts = new int[4];

    public enum Category {

        NOT_FLOW(0, "not_flowed", "Source never flow into sink"),
        FLOW_COND(1,  "flowed.cond", "Source flow into sink on some path"),
        FLOW_ALWAYS(2,  "flowed.always", "Source always flow into sink"),
        FLOW_UNKNOWN(3, "flowed.unknown", "Source may flow into sink, but guard condition has unk");


        public final String dirname; //目录名
        public final String description; //描述
        public final int index; //索引

        Category(int i, String dn, String desc) {
            dirname = dn;
            description = desc;
            index = i;
        }

        public String toString() {
            return dirname;
        }
    }

    static TreeSet<Pair<SootMethod, Stmt>> sites = new TreeSet<Pair<SootMethod, Stmt>>(
            new Comparator<Pair<SootMethod, Stmt>>() {
                public int compare(Pair<SootMethod, Stmt> a, Pair<SootMethod, Stmt> b) {
//                    return PrintDot.location(a.snd, false).compareTo(PrintDot.location(b.snd, false));
                    return a.snd.hashCode() - b.snd.hashCode();
                }
            }
    );

    static Set<Stmt> analyzed = new HashSet<Stmt>(); //已经放入sites中的分配器调用点

    public GraphAnalyzer(){
    }

    public int[] getCounts() {
        return counts;
    }

    public void findAndPrintLeaks(VFGraph vfg) throws Exception {
        graph = vfg;

        for (SootMethod method : FastCheck.reachableMethods) {
            if (!graph.isSource(method)){ //如果fun 不是init函数 且 不是已经声明的source
                if(!method.hasActiveBody()){
                    continue;
                }
                for (Unit unit : method.getActiveBody().getUnits()){ //遍历函数中的CFG节点
                    Stmt stmt = (Stmt) unit;
                    if (graph.isSourceCall(stmt)) //如果节点n是 已经声明的source
                        sites.add(new Pair<SootMethod, Stmt>(method, stmt)); //添加到sites中
                }
            }
        }

        for (int i = 1; !sites.isEmpty(); i++) {
            Pair<SootMethod, Stmt> p = sites.pollFirst();
            analyzeSource(i, p.fst, p.snd); //分析第i个source，所在函数为p.fst，所在CFG节点为p.snd
        }
    }

    private void analyzeSource(int id, SootMethod method, Stmt site) throws Exception {
        Value val = VFGraph.getDefValue(site);
        VFGNode source = null;

        if(val instanceof Local){
            source = graph.get(site, val, true, method, -1);
        } else {
            source = graph.getRegion(val, site, method);
        }

        Slice s = new Slice(id, method, source, site, graph.easyTaintConfig); //不带卫兵的可达性检测

        Map<SinkLikeNode, BoolExpr> condToSinks = new HashMap<SinkLikeNode, BoolExpr>();

        BoolExpr globalCond = BoolExpr.TMP;

        if (s.reachesSink()) { //如果切片到达sink，进行带卫兵的可达性检测
            (new GuardsVFG(s)).genGuards(condToSinks); //生成VFG卫兵，也就是到每个sink的条件
            //输出流入每个sink的条件
//            for (BoolExpr expr : condToSinks.values()) {
//                System.out.println(expr);
//            }
            globalCond = simplify(computeLeakCond(condToSinks, VFGraph.getDefValue(site), s)); //计算到达任意sink的条件并化简
        }

        s.kind = getKind(s, globalCond); //判断slice的类型
        
        List<BoolExpr> sol = null; //解
        if(s.kind == Category.FLOW_COND){ //如果在某些条件下流入sink，使用SAT求解器进行求解
            if(Options.notToSink) //如果要求的是未流入sink的解，对条件取反
                globalCond = globalCond.not();
            BoolExpr branchCorr = genBranchCorrelation(globalCond); //一致性公式，表示路径上的所有Switch节点有且仅有一个被选择
            sol = SATProblem.solve(globalCond/*.and(branchCorr)*/); //进行求解
            if (sol.isEmpty()){ //如果无解
                if(Options.notToSink) //不流入sink无解，表示一定流入sink
                    s.kind = Category.FLOW_ALWAYS;
                else //流入sink无解，表示一定不流入sink
                    s.kind = Category.NOT_FLOW;
            } else
                for (BoolExpr e : sol) //TODO：什么时候会出现这种情况
                    if (e == BoolExpr.UNK){ //泄漏解中存在Unknown
                        s.kind = Category.FLOW_UNKNOWN;
                        break;
                    }
        }

        List<BoolExpr> originalSol = sol; //保存解
        if(sol != null && s.kind != Category.FLOW_UNKNOWN){ //只有在不包含unknown的情况下才会清除
            List<BoolExpr> tmp = null;
            if (Options.cleanupPath && sol.size() > 1) //消除不必要的测试，并对相关测试进行排序
                tmp = cleanCond(site, sol, s);
            if (tmp == null)
                sortPath(sol); //对sol进行排序
            else //在cleanLeakCond函数内的遍历顺序已经进行了排序
                sol = tmp;
        }

        //输出分类描述
        System.out.println(s.kind.description);
        counts[s.kind.index]++;

        //如果存在解，输出解的描述
        if(sol != null && !sol.isEmpty()){
            //输出一个解
            System.out.print("solution:");
            for (BoolExpr boolExpr : sol) {
                System.out.print("    " + boolExpr);
            }
            System.out.println();
            //输出原子对应的CFG语句
            for (BoolExpr boolExpr : sol) {
                System.out.println(boolExpr.longMessage(false));
//                while(boolExpr instanceof Not){
//                    Not not = (Not) boolExpr;
//                    boolExpr = not.base;
//                }
//                assert boolExpr instanceof Atom;
//                Atom atom = (Atom)boolExpr;
//                System.out.println(boolExpr + " :" + atom.cond.toString() + " [" + atom.val + "]");
            }
        }

        if(Options.genDot || Options.genHtml){
            Set<Atom> alltests = new HashSet<Atom>();
            PrintDot.printDot(graph, s, alltests);
            PrintDot.generatePNG(s);
            if(Options.genHtml){
                PrintHtml.printHtml(s, sol, null, alltests, Options.genDot);
            }
        }
    }

    public static BoolExpr simplify(BoolExpr glc) { //通过BDD对BoolExpr进行化简
        if (glc.height < 100) {
            BDDExpr b = glc.toBDD(); //将BoolExpr转换成BDD
            b.simplify(); //对BDD进行化简
            glc = b.toGuard(); //将BDD转换为BoolExpr
        }
        return glc;
    }

    //计算全局条件，到每个sink的条件为condToSinks，要追踪的值为srcValue，切片为s
    private static BoolExpr computeLeakCond(Map<SinkLikeNode, BoolExpr> condToSinks, Value srcValue, Slice s) { //计算全局条件
        BoolExpr globalCond = BoolExpr.FALSE;
        for (SinkLikeNode fr : condToSinks.keySet()) { //对所有到达sink的条件进行或运算，得到到达任意sink的条件
            Value sinkValue = fr.getSinkValue();
            globalCond = globalCond.or(filterNC(filterNC(condToSinks.get(fr), sinkValue, s), srcValue, s));
        }
        return globalCond;
    }

    private static BoolExpr filterNC(BoolExpr g, Value freed, Slice s) { //对freed过滤null常量  TODO：
//        if (!Options.filterNullChecks) //如果选项不过滤null，返回g
//            return g;
//
//        if (g.isTestLikeNull(s, freed, false)) //replaces null checks (freed == null) by false
//            return BoolExpr.FALSE;
//
//        if (g.isTestLikeNull(s, freed, true)) //replaces null checks (freed != null) by true
//            return BoolExpr.TRUE;
//
//        if (g instanceof And) { //如果g是合取，分别对其两个子布尔表达式进行过滤，对结果求合取
//            And ga = (And) g;
//            return filterNC(ga.a, freed, s).and(filterNC(ga.b, freed, s));
//        }
//
//        if (g instanceof Or) { //如果g是析取，分别对其两个子布尔表达式进行过滤，对结果求析取
//            Or ga = (Or) g;
//            return filterNC(ga.a, freed, s).or(filterNC(ga.b, freed, s));
//        }
//
//        if (g instanceof Not) { //如果g是非，对其子布尔表达式进行过滤，对结果取非
//            Not ga = (Not) g;
//            return filterNC(ga.base, freed, s).not();
//        }

        return g;
    }

    static List<BoolExpr> cleanCond(Stmt src, List<BoolExpr> path, Slice s) { //只会找到一条泄漏路径
//        Set<Stmt> visited = new HashSet<Stmt>();
//        List<BoolExpr> toReturn = new ArrayList<BoolExpr>();


        sortPath(path);
        return path;
    }

    public static void sortPath(List<BoolExpr> path) {
        Collections.sort(path, new Comparator<BoolExpr> () {
            public int compare(BoolExpr o1, BoolExpr o2) {
//                return o1.longMessage(false).compareTo(o2.longMessage(false));
                return o1.toString().compareTo(o2.toString());
            }
        });
    }

    private static Category getKind(Slice s, BoolExpr cond) {
        if(!s.reachesSink()){
            return Category.NOT_FLOW;
        }

        if (cond.height <= Options.maxTrackedHeight) { // 条件表达式高度小于最大限制
            if (cond == BoolExpr.TRUE) //一定流入sink
                return Category.FLOW_ALWAYS;

            if (cond.containsUnk()) //在一定条件下流入sink，但是条件中包含Unknown
                return Category.FLOW_UNKNOWN;

            return Category.FLOW_COND; //在一定条件下流入sink
        }

        return Category.FLOW_UNKNOWN; //超出了追踪高度限制
    }

    private static BoolExpr genBranchCorrelation(BoolExpr e) { //为e中提到的所有分支生成分支相关性
        BoolExpr b = BoolExpr.TRUE;
        Set<Stmt> done = new HashSet<Stmt>(); //已经处理的分支节点
        for (Atom a : e.getAtoms()) { //对e中所有的原子
            Stmt s = a.getTest(); //原子a所在的分支节点s
            if (!done.contains(s)) {
                done.add(s);
                if (s instanceof SwitchStmt) { //s是switch分支节点
                    int numSuccs = ((SwitchStmt) s).getTargets().size();
                    if(((SwitchStmt) s).getDefaultTarget() != null)
                        numSuccs++;
                    BoolExpr clause = BoolExpr.FALSE;
                    for (int i = 0; i < numSuccs; i ++) //将s所有后继的原子进行析取，得到该Switch分支的所有条件的并
                        clause = clause.or(Atom.get(s, i));
                    b = b.and(clause);
                    for (int i = 0; i < numSuccs; i ++)
                        for (int j = i+1; j < numSuccs; j ++)
                            b = b.and(Atom.get(s,i).not() //合取 i和j分支公共的条件的非，表示不能同时满足两个分支
                                    .or(Atom.get(s,j).not()));
                }
            }
        }
        return b;
    }
}
