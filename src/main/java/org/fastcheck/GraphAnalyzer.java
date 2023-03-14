package org.fastcheck;

import org.fastcheck.bool.*;
import org.fastcheck.util.BDDExpr;
import org.fastcheck.util.Pair;
import org.fastcheck.vfg.SinkLikeNode;
import org.fastcheck.vfg.VFGNode;
import org.fastcheck.vfg.VFGraph;
import soot.*;
import soot.jimple.Stmt;

import java.util.*;

public class GraphAnalyzer {
    static VFGraph graph = null;

    public enum Category {

        NOT_FLOW(0, "not_flowed", "Sources never flow into sink"),
        FLOW_ALWAYS(1,  "flowed.always", "Sources always flow into sink"),
        FLOW_COND(2,  "flowed.cond", "Sources flow into sink on some path"),
        FLOW_UNKNOWN(3, "flowed.unknown", "Sources may flow into sink, but guard condition has unk");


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
//                    return PrintDot.location(a.snd, false).compareTo(PrintDot.location(b.snd, false));  //TODO
                    return 0;
                }
            }
    );

    static Set<Stmt> analyzed = new HashSet<Stmt>(); //已经放入sites中的分配器调用点

    public static void findAndPrintLeaks(VFGraph vfg) throws Exception {
        graph = vfg;

        for (SootClass sc :Scene.v().getApplicationClasses()){
            for (SootMethod method : sc.getMethods()) {
                if (!VFGraph.isSource(method)) //如果fun 不是init函数 且 不是已经声明的source
                    for (Unit unit : method.getActiveBody().getUnits()){ //遍历函数中的CFG节点
                        Stmt stmt = (Stmt) unit;
                        if (VFGraph.isSourceCall(stmt)) //如果节点n是 已经声明的source
                            sites.add(new Pair<SootMethod, Stmt>(method, stmt)); //添加到sites中
                    }
            }
        }

        for (int i = 1; !sites.isEmpty(); i++) {
            Pair<SootMethod, Stmt> p = sites.pollFirst();
            analyzeSource(i, p.fst, p.snd); //分析第i个source，所在函数为p.fst，所在CFG节点为p.snd
        }
    }

    private static void analyzeSource(int id, SootMethod method, Stmt site) throws Exception {
        Value val = VFGraph.getDefValue(site);
        VFGNode source = null;

        if(val instanceof Local){
            source = graph.get(site, val, true, method, -1);
        } else {
            source = graph.getRegion(val, site, method);
        }

        Slice s = new Slice(id, method, source, site); //不带卫兵的可达性检测

        Map<SinkLikeNode, BoolExpr> condToSinks = new HashMap<SinkLikeNode, BoolExpr>();

        BoolExpr globalCond = BoolExpr.TMP;

        if (s.reachesSink()) { //如果切片到达sink，进行带卫兵的可达性检测
            (new GuardsVFG(s)).genGuards(condToSinks); //生成VFG卫兵，也就是到每个sink的条件
            globalCond = simplify(computeLeakCond(condToSinks, VFGraph.getDefValue(site), s)); //计算泄漏条件并化简
        }

        s.kind = getKind(s, globalCond);
        System.out.println(s.kind.description);

        List<BoolExpr> flowedSol = null; //流入到sink的条件的解

        if(s.kind == Category.FLOW_COND || s.kind == Category.FLOW_ALWAYS){
            flowedSol = SATProblem.solve(globalCond); //对流入sink的条件进行求解

            if (flowedSol == null || flowedSol.isEmpty()) //没有泄漏解
                s.kind = Category.FLOW_ALWAYS;
            else
                for (BoolExpr e : flowedSol)
                    if (e == BoolExpr.UNK) //泄漏解中存在Unknown
                        s.kind = Category.FLOW_UNKNOWN;
        }

        //输出流入sink的条件
        for (BoolExpr expr : condToSinks.values()) {
            System.out.println(expr);
        }

//        //输出原子对应的CFG语句
//        assert flowedSol != null;
//        for (BoolExpr boolExpr : flowedSol) {
//            while(boolExpr instanceof Not){
//                Not not = (Not) boolExpr;
//                boolExpr = not.base;
//            }
//            assert boolExpr instanceof Atom;
//            Atom atom = (Atom)boolExpr;
//            System.out.println(boolExpr + " :" + atom.cond.toString() + " [" + atom.val + "]");
//        }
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
        for (SinkLikeNode fr : condToSinks.keySet())  {
            Value sinkValue = fr.getSinkValue();
            globalCond = globalCond.or(filterNC(filterNC(condToSinks.get(fr), sinkValue, s), srcValue, s)); //德摩根律
        }
        return globalCond;
    }

    private static BoolExpr filterNC(BoolExpr g, Value freed, Slice s) { //对freed过滤null常量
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
}
