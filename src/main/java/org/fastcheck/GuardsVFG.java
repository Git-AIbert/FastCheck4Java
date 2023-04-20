package org.fastcheck;

import org.fastcheck.bool.BoolExpr;
import org.fastcheck.util.TwoLevelMap;
import org.fastcheck.vfg.*;
import soot.Value;

import java.util.Map;

public class GuardsVFG {

    Slice slice = null; //要处理的切片
    EdgeSet edges; //已访问过的边集合
    VFGNode currentTarget = null; //当前处理的目标节点

    public GuardsVFG(Slice s) {
        slice = s;
    }

    public void genGuards(Map<SinkLikeNode, BoolExpr> condToSinks) {
        assert slice.reachesSink();
        for (SinkLikeNode sinkLikeNode : slice.sinks) { //处理所有到sink的路径
            currentTarget = sinkLikeNode; //将当前要处理的sink作为target
            edges = new EdgeSet(); //已访问的边
            BoolExpr g = genGuard(slice.source); //生成从source到该sink的释放条件
            condToSinks.put(sinkLikeNode, g); //将该sink及其释放条件添加到condToSinks
        }
    }

    private BoolExpr genGuard(VFGNode start) { // vguard(start, target) 计算从start到target节点的guard
        BoolExpr g = null;
        if (!slice.inSlice(start)) //如果start不在slice内
            return null;
        g = BoolExpr.FALSE; //初始假设条件为false
        for (VFGNode s : start.succs){ //对VFG节点的每个后继节点s
            if (slice.inSlice(s)) { //只计算在slice内的节点，也就是能到达sink的路径
                if (!edges.containsEdge(start, s)) { //如果该边已被访问过，则该边不会再走，会导致卫兵条件变强
                    BoolExpr gedge; //当前计算的值流边的条件
                    if ((start instanceof ParamAtCall) || (start instanceof ReturnNode)
                            || (start instanceof RegionNode) || (s instanceof RegionNode)){
                        gedge = BoolExpr.TRUE; //调用和返回节点的条件为true
                    } else { //只有AssignNode和ParamAtEntry才会计算条件
                        gedge = start.guards.get(s);
                        if (gedge == BoolExpr.TMP) { //还未计算该VFG边的卫兵
                            assert start.hasDef();
                            Value v = start.getDef();
                            //计算值流图 start -> s 对应的的CFG的卫兵
                            gedge = GuardsCFG.computeGuard(v, start.getCFGNode(), s.getCFGNode(), start.getMethod(), slice);
                            start.guards.put(s, gedge);
                        }
                        if (edges.hasEdge(start)) //在第一次迭代后退出时删除测试条件，会导致卫兵条件变弱
                            gedge = BoolExpr.TRUE;
                    }
                    edges.put(start, s, true); //访问过 start -> s
                    BoolExpr gf = genGuard(s); // 计算从s到currentTarget的卫兵
                    edges.put(start, s, false); //回溯
                    assert (gf != null);
                    g = g.or(gf.and(gedge)); //对每条路径的卫兵进行合取，对不同路径的卫兵进行析取
                }
            }
        }
        if (start == currentTarget) { // 搜索到了currentTarget
            g = BoolExpr.TRUE;
            if (!start.isSink())
                System.out.println(" >>>> VFGGuards: WARNING" );
            FastCheck.consumers.add(start.getMethod()); //sink（包括producer的返回节点）所在的函数均为consumer
        }
        return g;
    }

    static class EdgeSet extends TwoLevelMap<VFGNode, VFGNode, Boolean> {
        private static final long serialVersionUID = 1L;

        public EdgeSet() {
        }

        /** return if conttains edge from n to n.succ */
        public boolean containsEdge(VFGNode n, VFGNode s){
            if (get(n,s) == null)
                return false;
            return get(n,s);
        }

        /** return if conttains edge from n to n.succ */
        public boolean hasEdge(VFGNode n){
            if (!containsKey(n))
                return false;
            for (Boolean b : valuesOfFst(n))
                if (b)
                    return true;
            return false;
        }

        EdgeSet copy() {
            return (EdgeSet) super.clone();
        }

    }
}
