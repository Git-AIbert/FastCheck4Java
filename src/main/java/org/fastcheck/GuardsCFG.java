package org.fastcheck;

import org.fastcheck.bool.BoolExpr;
import org.fastcheck.util.IBitVector;
import org.fastcheck.util.Indexer;
import org.fastcheck.util.TwoLevelMap;
import org.fastcheck.vfg.VFGraph;
import soot.SootMethod;
import soot.Unit;
import soot.Value;
import soot.jimple.IfStmt;
import soot.jimple.Stmt;
import soot.jimple.SwitchStmt;
import soot.toolkits.graph.BriefUnitGraph;
import soot.toolkits.graph.ExceptionalUnitGraph;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GuardsCFG {
    private Value def = null;
    private Stmt end = null;
    private SootMethod method = null;

    private ExceptionalUnitGraph cfg;
    private Slice slice;
    Indexer<Unit> indexer;
    private Stmt exitNode = null;
    IBitVector<Unit> pdomCacheA; //是否已经进行了cache
    IBitVector<Unit> pdomCacheB; //cache的值，cache保存的是最终结果


    public GuardsCFG(Value value, Stmt cEnd, SootMethod m, Slice s) {
        def = value;
        end = cEnd;
        method = m;
        cfg = FastCheck.cfgInfo.getCFG(method);
        slice = s;
        indexer = new Indexer<Unit>(m.getActiveBody().getUnits()); //将节点索引化
//        exitNode = m.getCFG().exitNode;
        pdomCacheA = new IBitVector<Unit>(indexer); //由索引化的结果生成位向量
        pdomCacheB = pdomCacheA.copy();
    }

    // CFG节点 start 和 end 之间追踪 value，method是为了构造Indexer，s是为了化简对source产生的污点的非空的判断
    public static BoolExpr computeGuard(Value value, Stmt start, Stmt end, SootMethod method, Slice s){ //算法中的cguard函数
        BoolExpr guard = BoolExpr.UNK;
        if (start == null || end == null)
            return guard;

        Value defValue = VFGraph.getDefValue(start);
        assert defValue == null || defValue == value; //start未对任何表达式进行写入 或 对e进行了写入
        if (start == end) { // x = x; 有自环边，需要让start等于其唯一后继，避免计算cg时 from = end
            assert defValue != null;
            List<Unit> succs = FastCheck.cfgInfo.getCFG(method).getSuccsOf(start);
            assert succs.size() == 1;
            start = (Stmt)succs.get(0);
        }
        guard = (new GuardsCFG(value, end, method, s)).getGuard(start, new EdgeSet()); //构造函数传递要跟踪的表达式e、最终节点end、所在函数fun、切片s，计算起始点为start
        return guard;
    }

    Map<Stmt, BoolExpr> cache = new HashMap<Stmt, BoolExpr>();
    private BoolExpr getGuard(Stmt from, EdgeSet e) {
        //TODO：计算后向支配
        if (from.equals(end))
            return BoolExpr.TRUE;

        if (cache.get(from) != null) // 如果已经计算过从from到end的卫兵
            return cache.get(from);

        BoolExpr guard = BoolExpr.FALSE; // 假设卫兵为false
        List<Unit> succsOfFrom = cfg.getSuccsOf(from);
        for (int i = 0; guard != BoolExpr.TRUE && i < succsOfFrom.size(); i ++) { //遍历from的所有后继节点，如果卫兵已经是true，退出循环
            if (!e.containsEdge(from, i)) { // 如果还未访问过from到第i个后继的边，每个边只访问一遍，会导致卫兵条件变强
                Stmt succ = (Stmt)succsOfFrom.get(i); // from的第i个后继节点succ
                if (VFGraph.getDefValue(succ) != def || succ == end) { //succ没有对def进行重新定义 或 succ是end
                    BoolExpr ci;
                    if (e.hasEdge(from)) //在第一次迭代后退出时删除测试条件，会导致卫兵条件变弱
                        ci = BoolExpr.TRUE;
                    else //第一次访问from
                        ci = getDirectGuard(from, i); //计算从from到第i个节点的cond //TODO：找到控制流入和语句后继的规律
                    e.addEdge(from, i); //将from -> i的边加入已访问的边集
                    ci = ci.and(getGuard(succ, e)); //对每条路径的卫兵进行合取
                    e.removeEdge(from, i); //回溯
                    guard = guard.or(ci); //对不同路径的卫兵进行析取
                }
            }
        }
        cache.put(from, guard); // 将该卫兵结果放入缓存
        return guard;
    }

    TwoLevelMap<Stmt, Integer, BoolExpr> branches = new TwoLevelMap<Stmt, Integer, BoolExpr>();
    private BoolExpr getDirectGuard(Stmt n, int branch) { //计算n到其第branch个CFG后继的直接卫兵
        BoolExpr g = branches.get(n, branch);
        if (g == null) { //如果还未对该分支进行计算
            g = BoolExpr.TRUE;

            if(n instanceof IfStmt || n instanceof SwitchStmt){  //如果n是分支节点，返回到第branch个分支的条件 TODO：这里的分支是cfg中的分支还是Stmt的分支，它们是否一致
                g = BoolExpr.getAtom(n, branch);
            }

//            if (g.isTestLikeNull(slice, def, false)) //判断g是否是对null的结果为false的测试 TODO：
//                g = BoolExpr.FALSE;
//
//            if (g.isTestLikeNull(slice, def, true)) //判断g是否是对null的结果为true的测试
//                g = BoolExpr.TRUE;

            branches.put(n, branch, g); //将计算结果放入branches
        }
        return g;
    }

    static class EdgeSet extends HashMap<Stmt,Integer> {
        private static final long serialVersionUID = 1L;

        public EdgeSet() {
        }

        /** add edge from n to n.succ */
        public void addEdge(Stmt n, int succ) {
            Integer i = get(n);
            int val = (i == null) ? 0 : i;
            if (succ >= 32)
                throw new RuntimeException("switch with too many succesors,"
                        + " need to update implementation");
            val |= 1<<succ;
            put(n, val);
        }

        /** add edge from n to n.succ */
        public void removeEdge(Stmt n, int succ) {
            Integer i = get(n);
            int val = (i == null) ? 0 : i;
            if (succ >= 32)
                throw new RuntimeException("switch with too many succesors,"
                        + " need to update implementation");
            val &= (~(1<<succ));
            put(n, val);
        }


        /** return if conttains edge from n to n.succ */
        public boolean containsEdge(Stmt n, int succ){
            Integer i = get(n);
            return (i != null && ((i & 1<<succ) != 0));
        }

        /** return if conttains edge from n to n.succ */
        public boolean hasEdge(Stmt n){
            Integer i = get(n);
            return (i != null && i > 0);
        }

    }
}
