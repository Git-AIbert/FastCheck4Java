package org.fastcheck;

import org.fastcheck.sourceSink.EasyTaintConfig;
import org.fastcheck.util.Pair;
import org.fastcheck.util.TwoLevelMap;
import org.fastcheck.vfg.*;
import soot.SootMethod;
import soot.jimple.Stmt;

import java.util.*;

public class Slice {
    int id;
    boolean producer;
    VFGNode source;
    SootMethod method;
    Stmt sourceSite;
    Set<VFGNode> nodes = new HashSet<VFGNode>();
    Set<VFGNode> reachable = new HashSet<VFGNode>();
    Set<RegionNode> regions = new HashSet<RegionNode>();
    Set<SinkLikeNode> sinks = new HashSet<SinkLikeNode>();
    GraphAnalyzer.Category kind;
    EasyTaintConfig easyTaintConfig;


    public Slice(int i, SootMethod m, VFGNode s, Stmt site, EasyTaintConfig easyTaintConfig){
        id = i;
        source = s;
        method = m;
        sourceSite = site;
        nodes.add(s);
        this.easyTaintConfig = easyTaintConfig;

        forwardTraversal();
        backwardTraversal();
    }

    public void forwardTraversal() {
        Stack<Pair<VFGNode, VFGNode>> worklist = new Stack<Pair<VFGNode, VFGNode>>();

        assert source != null;
        worklist.push(new Pair<VFGNode, VFGNode>(source, null));
        Map<VFGNode, Set<ReturnNode>> summary = new HashMap<VFGNode, Set<ReturnNode>>(); //保存函数定义参数 以及 返回节点集合
        TwoLevelMap<VFGNode, Stmt, VFGNode> unmap = new TwoLevelMap<VFGNode, Stmt, VFGNode>(); //（Entry节点，调用点，src）
        Set<ReturnNode> tentativeSinks = forwardCFL(worklist, unmap, summary); //暂定的sink，也就是分配器函数的返回

        if (reachesRegion()) { //如果遇到region，该切片还包括返回后到达的部分，此时使用简单的可达性（不匹配调用边）是为了确定是否达到任何sink
            for (VFGNode n : tentativeSinks)
                worklist.add(new Pair<VFGNode, VFGNode>(n, null));
            tentativeSinks = forwardCFL(worklist, unmap, summary);
            assert (tentativeSinks == null);
        } else {
            for (ReturnNode n : tentativeSinks) {
                n.setSink(); //返回节点n是sink
                sinks.add(n); //添加到sink中
                for (VFGNode call : n.succs) { //返回节点的后继是调用点call
                    registerProducerCall(call.getMethod(), call.getCFGNode()); //注册该（调用点所在函数，CFG调用点）为生产者调用，调用点也就是source
                }
            }
            if (!producer) { //注册该切片为method中的producers
                producer = true;
                Set<Slice> ls = FastCheck.producers.get(method);
                if (ls == null) {
                    ls = new HashSet<Slice>();
                    FastCheck.producers.put(method, ls);
                }
                ls.add(this);
            }
        }
    }

    private Set<ReturnNode> forwardCFL(
            Stack<Pair<VFGNode, VFGNode>> worklist,
            TwoLevelMap<VFGNode, Stmt, VFGNode> unmap, //（函数调用节点，函数调用所在CFG节点，保存的上下文source节点）
            Map<VFGNode, Set<ReturnNode>> summary) {
        Set<ReturnNode> tentativeSinks = null; //暂定的sink集合
        if (!reachesRegion()) //第一次进行CFL可达性分析，收集潜在的sink
            tentativeSinks = new HashSet<ReturnNode>();

        while (!worklist.isEmpty()) {
            Pair<VFGNode, VFGNode> p = worklist.pop();
            VFGNode n = p.fst;
            VFGNode src = p.snd; //节点n所对应的source，在source所在函数内为null，否则为source传递到的参数

            if (reachable.contains(n))
                continue;

            reachable.add(n);

            if(n instanceof SinkNode){ //sink节点
                sinks.add((SinkLikeNode) n);
            } else if(n instanceof RegionNode){ //区域节点
                for (VFGNode s : n.succs) {
                    assert s != null;
                    worklist.add(new Pair<VFGNode, VFGNode>(s, null));
                }
                if (!reachesRegion()) { //第一次遇到RegionNode，直接退出，将ReturnNode放入worklist后进行第二次分析
                    regions.add((RegionNode) n);
                    break;
                }
                regions.add((RegionNode) n);
            } else if (reachesRegion() || n instanceof AssignNode || n instanceof ParamAtEntry ||
                    (n instanceof ParamAtCall && ((ParamAtCall) n).isWrapper())) {
                for (VFGNode s : n.succs) {
                    assert s != null;
                    worklist.push(new Pair<VFGNode, VFGNode>(s, src));
                }
            } else if (n instanceof ParamAtCall) { //调用参数
                for (VFGNode s : n.succs) { //n的后继节点s，一定是ParamAtEntry
                    assert s instanceof ParamAtEntry;
                    if (!unmap.containsKeys(s, n.getCFGNode())) { //如果unmap不包含 (ParamAtEntry, ParamAtCall.getCFGNode())
                        unmap.put(s, n.getCFGNode(), src); //将 (ParamAtEntry, ParamAtCall.getCFGNode(), src) 放入unmap中
                    }
                    // 重用summary
                    if (summary.get(s) != null){
                        for (ReturnNode ret : summary.get(s)) //找到该定义函数的返回节点（可能有多个）
                            for (VFGNode ncall : ret.succs) //返回节点的后继ncall
                                if (ncall.getCFGNode() == n.getCFGNode()) { //ncall是n对应的返回点
                                    worklist.add(new Pair<VFGNode, VFGNode>(ncall, src)); //将 (ncall, src) 放入worklist
                                }
                    }else {
                        worklist.push(new Pair<VFGNode, VFGNode>(s, s)); //将 (ParamAtEntry，ParamAtEntry) 放入worklist
                    }
                }
            } else { //返回节点
                assert n instanceof ReturnNode;
                if (method == n.getMethod()) //在分配点所在函数内
                    tentativeSinks.add((ReturnNode) n); //将该返回点添加到tentativeSinks中
                else { //不在分配点所在函数内
                    //在被调函数内，添加summary
                    if (src != null) {
                        Set<ReturnNode> rets = summary.get(src);
                        if (rets == null) {
                            rets = new HashSet<ReturnNode>();
                            summary.put(src, rets); //将(src, rets)添加到summary中
                        }
                        rets.add((ReturnNode) n);
                    }
                    //传播到调用上下文
                    //从unmap中找到entry对应的上下文CFG节点
                    Set<Stmt> context = (src == null || unmap.get(src) == null) ? null : unmap.get(src).keySet();
                    assert context != null : n.getMethod(); //一定存在上下文
                    for (VFGNode s : n.succs){ //如果s属于调用的上下文，将s添加到worklist
                        if (context.contains(s.getCFGNode())) {
                            worklist.push(new Pair<VFGNode, VFGNode>(s, unmap.get(src, s.getCFGNode())));
                        }
                    }
                }
            }
        }

        return tentativeSinks;
    }

    boolean reachesRegion() {
        return !regions.isEmpty();
    }

    boolean reachesSink() {
        return !sinks.isEmpty();
    }

    private static void registerProducerCall(SootMethod method, Stmt callSite) {
        if (!GraphAnalyzer.analyzed.contains(callSite)) {
            assert method != null;
            GraphAnalyzer.analyzed.add(callSite); //标记该分配器调用点已被分析
            GraphAnalyzer.sites.add(new Pair<>(method, callSite)); //添加调用点到分配点集合sites中，在之后进行分析
        }
    }

    public void backwardTraversal() {
        Stack<VFGNode> worklist = new Stack<VFGNode>();

        worklist.addAll(sinks); //将所有sink加入到worklist中
        while (!worklist.isEmpty()) {
            VFGNode n = worklist.pop();
            if (!nodes.contains(n) && reachable.contains(n)) { //nodes如果不包含节点n，且n是source可达的
                nodes.add(n);//将n添加到nodes中
                worklist.addAll(n.preds);
            }
        }
    }

    boolean inSlice(VFGNode n) {
        return (nodes.contains(n));
    }

    public int name() {
        return id;
    }
}
