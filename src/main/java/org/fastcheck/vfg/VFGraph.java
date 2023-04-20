package org.fastcheck.vfg;

import com.google.protobuf.FieldType;
import org.fastcheck.CFGInfo;
import org.fastcheck.FastCheck;
import org.fastcheck.sourceSink.EasyTaintConfig;
import org.fastcheck.sourceSink.EasyTaintWrapper;
import org.fastcheck.sourceSink.TaintTransfer;
import org.fastcheck.analysis.ReachingDefAnalysis;
import org.fastcheck.bool.BoolExpr;
import org.fastcheck.util.ThreeLevelMap;
import soot.*;
import soot.jimple.*;
import soot.jimple.internal.JArrayRef;
import soot.jimple.internal.JInstanceFieldRef;
import soot.jimple.spark.sets.PointsToSetInternal;
import soot.jimple.toolkits.callgraph.CallGraph;
import soot.jimple.toolkits.callgraph.Edge;
import soot.toolkits.graph.ExceptionalUnitGraph;
import soot.toolkits.scalar.FlowSet;

import java.util.*;

import static org.fastcheck.sourceSink.EasyTaintWrapper.MethodWrapType.NotRegistered;

public class VFGraph {

    public EasyTaintConfig easyTaintConfig;
    public EasyTaintWrapper easyTaintWrapper;

    public ThreeLevelMap<Stmt, Value, Boolean, VFGNode> nodes = new ThreeLevelMap<Stmt, Value, Boolean, VFGNode>();
    public Map<Object, RegionNode> regions = new HashMap<Object, RegionNode>();

    public VFGraph(EasyTaintConfig easyTaintConfig, EasyTaintWrapper easyTaintWrapper) {
        this.easyTaintConfig = easyTaintConfig;
        this.easyTaintWrapper = easyTaintWrapper;
    }

    public void constructUnguardedGraph() throws Exception {
        for (SootMethod method : FastCheck.reachableMethods) {
            //生成控制流图
            if(!method.hasActiveBody()){
                continue;
            }
            ExceptionalUnitGraph cfg = FastCheck.cfgInfo.getCFG(method);
            //到达定义分析
            ReachingDefAnalysis reachDef = new ReachingDefAnalysis(cfg);
            //构造方法method的值流图
            addMethodDependences(method, reachDef);
        }
    }

    public void addMethodDependences(SootMethod method, ReachingDefAnalysis reachDef) throws Exception {
        for (Unit unit : method.getActiveBody().getUnits()) {
            assert unit instanceof Stmt;
            Stmt stmt = (Stmt)unit;
            //如果是
            if(stmt instanceof IdentityStmt)
                continue;
            Value defValue = getDefValue(stmt);
            VFGNode node = null;
            //创建新节点
            if(defValue != null){
                node = get(stmt, defValue, true, method, -1);
                if(!(defValue instanceof Local)){
                    node.addSucc(getRegion(defValue, stmt, method), BoolExpr.TRUE);
//                    if(defValue instanceof ArrayRef){ //如果是数组，还要直接污染数组名
//                        Value base = ((ArrayRef) defValue).getBase();
//                        node.addSucc(getRegion(base, stmt, method), BoolExpr.TRUE);
//                    }
                }
                //TODO：数组，需要别名关系
                if(defValue instanceof Local && defValue.getType() instanceof ArrayType){ //样例：<de.ecspride.LoopExample1: void onCreate(android.os.Bundle)>
                    //不只要传递数组名，还要传递数组所在的区域
                    JArrayRef arrayRef = new JArrayRef(defValue, IntConstant.v(0));
                    VFGNode array_region = getRegion(arrayRef, stmt, method);
                    node.addSucc(array_region, BoolExpr.TRUE);
                }
            }
            //如果是非调用的赋值语句，与其等号右侧变量的定义连接
            if(node != null && stmt instanceof AssignStmt && !stmt.containsInvokeExpr()){
                Value rightVal = ((AssignStmt) stmt).getRightOp();
                connectWithDef(method, stmt, rightVal, reachDef.getFlowBefore(stmt), node);
//                if(rightVal.getType() instanceof ArrayType && !(rightVal instanceof NewArrayExpr)
//                        && defValue.getType() instanceof ArrayType){
//                    JArrayRef right_array = new JArrayRef(rightVal, IntConstant.v(0));
//                    VFGNode right_region = getRegion(right_array, stmt, method);
//                    JArrayRef left_array = new JArrayRef(defValue, IntConstant.v(0));
//                    VFGNode left_region = getRegion(left_array, stmt, method);
//                    right_region.addSucc(left_region, BoolExpr.TRUE);
//                }
            }
            //如果是有返回值的返回语句
            if(node == null && stmt instanceof ReturnStmt){
                Value retVal = ((ReturnStmt)stmt).getOp();
                VFGNode ret = get(stmt, retVal, false, method, 0);
                connectWithDef(method, stmt, retVal, reachDef.getFlowBefore(stmt), ret);
            }
            //如果是调用语句
            if(stmt.containsInvokeExpr()){
                CallGraph cg = Scene.v().getCallGraph(); //获取调用图
                Iterator<Edge> edgeIterator = cg.edgesOutOf(stmt); //调用图边迭代器
                InvokeExpr invokeExpr = stmt.getInvokeExpr(); //调用表达式
                if(invokeExpr instanceof DynamicInvokeExpr){
                    throw new Exception("未处理的调用类型");
                }
                if(invokeExpr instanceof InstanceInvokeExpr){
                    //base定值->base
                    InstanceInvokeExpr instanceInvokeExpr = (InstanceInvokeExpr) invokeExpr;
                    Value baseVal = instanceInvokeExpr.getBase();
                    VFGNode base = get(stmt, baseVal, false, method, -1);
                    connectWithDef(method, stmt, baseVal, reachDef.getFlowBefore(stmt), base);
                    //TODO：base的成员变量 -> base
                    VFGNode base_region = getRegion(baseVal, stmt, method);
                    base_region.addSucc(base, BoolExpr.TRUE);
                }
                //实参定值->实参
                for(int i = 0; i < stmt.getInvokeExpr().getArgCount(); i++){
                    Value argVal = stmt.getInvokeExpr().getArg(i);
                    VFGNode arg = get(stmt, argVal, false, method, i); //实参节点
                    connectWithDef(method, stmt, argVal, reachDef.getFlowBefore(stmt), arg);
                    if(argVal.getType() instanceof ArrayType){
                        //示例：<test.ArrayTestCode: void arrayAsListTest()>
                        //数组名参数不只要连接数组定义，还要连接数组别名区域定义
                        getRegion(argVal, stmt, method).addSucc(arg, BoolExpr.TRUE);
                    }
                }
                while(edgeIterator.hasNext()){ //TODO：spark如何处理对库类方法的调用
                    SootMethod tgt = edgeIterator.next().tgt();
                    if(tgt != null &&
                            tgt.getSubSignature().equals(invokeExpr.getMethod().getSubSignature())){
                        //如果是source函数
                        if(easyTaintConfig.isSourceMethod(tgt))
                            continue;
                        //如果是sink函数
                        if(easyTaintConfig.isSinkMethod(tgt))
                            continue;
                        //如果是wrapper函数，直接使用转移规则
                        EasyTaintWrapper.MethodWrapType wrapType = easyTaintWrapper.getMethodWrapType(tgt);
                        switch (wrapType){
                            case CreateTaint:
                                if(invokeExpr instanceof InstanceInvokeExpr) {
                                    InstanceInvokeExpr instanceInvokeExpr = (InstanceInvokeExpr) invokeExpr;
                                    Value baseVal = instanceInvokeExpr.getBase();
                                    VFGNode base = get(stmt, baseVal, false, method, -1);
                                    VFGNode base_region = getRegion(baseVal, stmt, method);
                                    for(int i = 0; i < instanceInvokeExpr.getArgCount(); i++){
                                        Value argVal = instanceInvokeExpr.getArg(i);
                                        VFGNode arg = get(stmt, argVal, false, method, i);
                                        arg.addSucc(base_region, BoolExpr.TRUE); //arg -> base.member
                                    }
                                    if(node != null){
                                        base.addSucc(node, BoolExpr.TRUE); //base -> result
                                        base_region.addSucc(node, BoolExpr.TRUE); //base.member -> result
                                        if(defValue.getType() instanceof ArrayType){
                                            //示例：<test.StringTestCode: void methodToCharArray()>
                                            //不只要传递数组名，还要传递数组所在的区域
                                            JArrayRef arg_array = new JArrayRef(defValue, IntConstant.v(0));
                                            VFGNode result_region = getRegion(arg_array, stmt, method);
                                            base.addSucc(result_region, BoolExpr.TRUE);
                                        }
                                    }
                                } else if (invokeExpr instanceof StaticInvokeExpr) {
                                    StaticInvokeExpr staticInvokeExpr = (StaticInvokeExpr) invokeExpr;
                                    if(node != null){
                                        VFGNode result_region = null;
                                        if(defValue.getType() instanceof ArrayType){
                                            JArrayRef result_array = new JArrayRef(defValue, IntConstant.v(0));
                                            result_region = getRegion(result_array, stmt, method);
                                        }
                                        for(int i = 0; i < staticInvokeExpr.getArgCount(); i++){ //arg -> result
                                            Value argVal = staticInvokeExpr.getArg(i);
                                            VFGNode arg = get(stmt, argVal, false, method, i);
                                            arg.addSucc(node, BoolExpr.TRUE);
                                            if(argVal.getType() instanceof ArrayType && defValue.getType() instanceof ArrayType){
                                                //示例：<test.ArrayTestCode: void copyTest()>
                                                //不只要传递数组名，还要传递数组所在的区域
                                                JArrayRef arg_array = new JArrayRef(argVal, IntConstant.v(0));
                                                VFGNode arg_region = getRegion(arg_array, stmt, method);
                                                arg_region.addSucc(result_region, BoolExpr.TRUE);
                                            }
                                        }
                                    }
                                }
                                continue;
                            case KillTaint:
                            case Exclude:
                                continue;
                            case NotRegistered:
                                break;
                        }
                        if(!tgt.hasActiveBody()){
                            break;
                        }
                        ArrayList<IdentityStmt> ids = FastCheck.cfgInfo.getIdentityStmts(tgt);
                        if(ids == null){
                            for (Unit u : tgt.getActiveBody().getUnits()) {
                                if(u instanceof IdentityStmt){
                                    FastCheck.cfgInfo.addIdentityStmt(tgt, (IdentityStmt) u);
                                }else {
                                    break;
                                }
                            }
                            ids = FastCheck.cfgInfo.getIdentityStmts(tgt);
                        }
                        //base->this
                        if(invokeExpr instanceof InstanceInvokeExpr){
                            InstanceInvokeExpr instanceInvokeExpr = (InstanceInvokeExpr) invokeExpr;
                            Value baseVal = instanceInvokeExpr.getBase();
                            VFGNode base = get(stmt, baseVal, false, method, -1);
                            IdentityStmt identityStmt = FastCheck.cfgInfo.getIdentityStmt(tgt, CFGInfo.THIS);
                            Value thizVal = identityStmt.getLeftOp();
                            VFGNode thiz = get(identityStmt, thizVal, true, tgt, -1);
                            base.addSucc(thiz, BoolExpr.TRUE);
                        }
                        //实参->形参
                        for(int i = 0; i < stmt.getInvokeExpr().getArgCount(); i++){
                            Value argVal = stmt.getInvokeExpr().getArg(i);
                            VFGNode arg = get(stmt, argVal, false, method, i); //实参节点
                            IdentityStmt identityStmt = FastCheck.cfgInfo.getIdentityStmt(tgt, i);
                            Value parVal = identityStmt.getLeftOp();
                            VFGNode par = get(identityStmt, parVal, true, tgt, i); //形参节点
                            arg.addSucc(par, BoolExpr.TRUE);
                        }
                        //返回变量->lhs
                        if(node != null){
                            ArrayList<ReturnStmt> rets = FastCheck.cfgInfo.getReturnStmt(tgt);
                            if(rets == null){
                                for (Unit u : tgt.getActiveBody().getUnits()) {
                                    if(u instanceof ReturnStmt){
                                        FastCheck.cfgInfo.addReturnStmt(tgt, (ReturnStmt) u);
                                    }
                                }
                                rets = FastCheck.cfgInfo.getReturnStmts(tgt);
                            }
                            if(rets != null){
                                for (ReturnStmt returnStmt : rets) {
                                    Value retVal = returnStmt.getOp();
                                    VFGNode ret = get(returnStmt, retVal, false, tgt, 0);
                                    ret.addSucc(node, BoolExpr.TRUE);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public static Value getDefValue(Stmt stmt){
        List<ValueBox> defBoxes = stmt.getDefBoxes();
        if(defBoxes != null && defBoxes.size() == 1){
            ValueBox valueBox = defBoxes.get(0);
            return valueBox.getValue();
        }
        return null;
    }

    //如果left为true，v是语句stmt中的lhs，该语句在方法method中，如果v是调用语句的形参，则argNum表示的形参的索引，argNum的唯一用处是看是否是sink
    public VFGNode get(Stmt stmt, Value v, boolean left, SootMethod method, int argNum) throws Exception {
        if(v instanceof CastExpr){
            v = ((CastExpr) v).getOp();
        }
        VFGNode node = nodes.get(stmt, v, left);
        if(node == null){
            if(isSinkCall(stmt, argNum)){ //stmt是对sink函数的调用，且传递的是第argNum个参数
                node = new SinkNode(stmt, argNum, method);
            } else if (v == getDefValue(stmt) &&
                    (isSourceCall(stmt) || stmt instanceof AssignStmt)){ //赋值和对source函数的调用都对应 VFG赋值节点
                node = new AssignNode(stmt, method);
            }else if (stmt.containsInvokeExpr()) { //调用
                node = new ParamAtCall(stmt, v, method, isWrapperCall(stmt));
            }else if (stmt instanceof IdentityStmt) { //入口
                node = new ParamAtEntry(stmt, v, method);
            } else if (stmt instanceof ReturnStmt){ //返回
                node = new ReturnNode(stmt, method);
            } else {
                throw new Exception("未找到的值流类型");
            }
            nodes.put(stmt, v, left, node);
        }
        return node;
    }

    public boolean isSourceCall(Stmt n) {
        if (n.containsInvokeExpr()) {
            return easyTaintConfig.isSourceMethod(n.getInvokeExpr().getMethod());
        }
        return false;
    }

    public boolean isSource(SootMethod method) {
        if (method == null)
            return false;
        return easyTaintConfig.isSourceMethod(method);
    }

    public boolean isSinkCall(Stmt n, int argNum) {
        if (n.containsInvokeExpr() && argNum >= 0) {
            return easyTaintConfig.isSinkMethod(n.getInvokeExpr().getMethod());
        }
        return false;
    }

    public boolean isWrapperCall(Stmt n) {
        if (n.containsInvokeExpr()) {
//            return easyTaintConfig.isTransferMethod(n.getInvokeExpr().getMethod());
            return easyTaintWrapper.getMethodWrapType(n.getInvokeExpr().getMethod())
                    != NotRegistered;
        }
        return false;
    }

    public VFGNode getRegion(Value v, Stmt where, SootMethod method) throws Exception {
        //首先获取v的指向集
        //然后从指向集中找到哈希值最小的那个Node
        //如果regions中有这个Node，直接返回该Node
        //否则使用v创建一个RegionNode，将<Node, RegionNode>添加到regions中，最后返回
        soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
        if(v instanceof StaticFieldRef){
            StaticFieldRef staticFieldRef = (StaticFieldRef) v;
            SootField field = staticFieldRef.getField();
            int hashCode;
            if(field.getType() instanceof PrimType) {
                hashCode = v.equivHashCode();
            }else {
                PointsToSet pointsToSet = pta.reachingObjects(field);
                assert pointsToSet instanceof PointsToSetInternal;
                PointsToSetInternal p2s = (PointsToSetInternal) pointsToSet;
                if(p2s.isEmpty())
                    hashCode = v.equivHashCode();
                else
                    hashCode = p2s.pointsToSetHashCode();
            }
            return getRegionInternal(v, where, method, hashCode);
        }else if(v instanceof InstanceFieldRef){
            InstanceFieldRef instanceFieldRef = (InstanceFieldRef) v;
            Value base = instanceFieldRef.getBase();
            SootField field = instanceFieldRef.getField();
            assert base instanceof Local; //TODO：不一定，如果不是Local，进行递归处理
            int hashCode; //计算表示该区域的哈希
            if(field.getType() instanceof PrimType) {
                //如果field是基本类型，不指向对象，所以只看base，如果base是别名且field是同一个域，则相互之间是别名关系
                PointsToSet pointsToSet = pta.reachingObjects((Local) base);
                assert pointsToSet instanceof PointsToSetInternal;
                PointsToSetInternal p2s = (PointsToSetInternal) pointsToSet;
                hashCode = 31 * p2s.pointsToSetHashCode() + field.equivHashCode();
            }else{
                PointsToSet pointsToSet = pta.reachingObjects((Local) base, field);
                assert pointsToSet instanceof PointsToSetInternal;
                PointsToSetInternal p2s = (PointsToSetInternal) pointsToSet;
                if(p2s.isEmpty())
                    hashCode = v.equivHashCode();
                else
                    hashCode = p2s.pointsToSetHashCode();
            }
            return getRegionInternal(v, where, method, hashCode);
        }else if(v instanceof ArrayRef){
            ArrayRef arrayRef = (ArrayRef) v;
            Value base = arrayRef.getBase();
            assert base instanceof Local;
            int hashCode;
            PointsToSet pointsToSet = pta.reachingObjects((Local) base);
//            pointsToSet = pta.reachingObjectsOfArrayElement(pointsToSet);
            assert pointsToSet instanceof PointsToSetInternal;
            PointsToSetInternal p2s = (PointsToSetInternal) pointsToSet;
            if(p2s.isEmpty())
                hashCode = v.equivHashCode();
            else
                hashCode = p2s.pointsToSetHashCode();
            return getRegionInternal(v, where, method, hashCode);
        }else if(v instanceof Local){ //表示污染区域节点Local.member，该区域通过local的hashCode检索
            //查找v的别名
            Local local = (Local)v;
            PointsToSet pointsToSet = pta.reachingObjects(local);
            PointsToSetInternal p2s = (PointsToSetInternal) pointsToSet;
            int hashCode = p2s.pointsToSetHashCode();
            //表示该区域
            if (v.getType() instanceof ArrayType) {
                return getRegionInternal(v, where, method, hashCode);
            }
            SootClass sootClass = Scene.v().getSootClass(local.getType().toString());
            AbstractSootFieldRef fieldRef = new AbstractSootFieldRef(sootClass, "member", G.v().soot_UnknownType(), false);
            JInstanceFieldRef instanceFieldRef = new JInstanceFieldRef(local, fieldRef);
            return getRegionInternal(instanceFieldRef, where, method, hashCode);
        }

        throw new Exception("未处理的区域类型");
    }

    private VFGNode getRegionInternal(Value v, Stmt where, SootMethod method, int hashCode) {
        RegionNode regionNode = regions.get(hashCode);
        if(regionNode == null){
            regionNode = new RegionNode(v);
            regions.put(hashCode, regionNode);
        }
        regionNode.addStmt(method, where);
        return regionNode;
    }

    // 找到方法method中语句where中的v的到达定义语句defs，创建或查找其对应的VFG节点，将其连接到节点node
    private void connectWithDef(SootMethod method, Stmt where,  Value v, FlowSet<Stmt> defs, VFGNode node) throws Exception {
        if(v != null){
            if(v instanceof Local){
                for (Stmt defStmt : defs) {
                    if(defines(defStmt, v, method)){
                        //TODO：修改
                        VFGNode def = get(defStmt, v, true, method, -1);
                        BoolExpr b;
                        if(node instanceof RegionNode){
                            b = BoolExpr.TRUE;
                        } else {
                            b = BoolExpr.TMP;
                        }
                        def.addSucc(node, b);
                    }
                }
            } else if (v instanceof Ref) {
                if(v instanceof InstanceFieldRef){
                    getRegion(v, where, method).addSucc(node, BoolExpr.TRUE);
                    InstanceFieldRef instanceFieldRef = (InstanceFieldRef) v;
                    Value base = instanceFieldRef.getBase();
                    connectWithDef(method, where, base, defs, node);
                } else if (v instanceof StaticFieldRef){
                    getRegion(v, where, method).addSucc(node, BoolExpr.TRUE);
                } else if (v instanceof ArrayRef){
                    getRegion(v, where, method).addSucc(node, BoolExpr.TRUE);
                } else {
                    throw new Exception("未处理的Ref类型");
                }
            } else if (v instanceof Expr) {
                if(v instanceof BinopExpr){
                    BinopExpr binopExpr = (BinopExpr) v;
                    Value op1 = binopExpr.getOp1();
                    Value op2 = binopExpr.getOp2();
                    connectWithDef(method, where, op1, defs, node);
                    connectWithDef(method, where, op2, defs, node);
                } else if (v instanceof UnopExpr){
                    UnopExpr unopExpr = (UnopExpr) v;
                    Value op = unopExpr.getOp();
                    connectWithDef(method, where, op, defs, node);
                } else if (v instanceof CastExpr){
                    CastExpr castExpr = (CastExpr) v;
                    Value op = castExpr.getOp();
                    connectWithDef(method, where, op, defs, node);
                } else if (v instanceof InstanceOfExpr){
                    InstanceOfExpr instanceOfExpr = (InstanceOfExpr) v;
                    Value op = instanceOfExpr.getOp();
                    connectWithDef(method, where, op, defs, node);
                } else {
                    assert v instanceof AnyNewExpr;
                    if(v instanceof NewArrayExpr){
                        NewArrayExpr newArrayExpr = (NewArrayExpr) v;
                        Value size = newArrayExpr.getSize();
                        connectWithDef(method, where, size, defs, node);
                    } else if (v instanceof NewExpr) {

                    } else if (v instanceof NewMultiArrayExpr){

                    }
                }
            } else if (!(v instanceof Constant)) {
                throw new Exception("未处理的Value类型");
            }
        }
    }

    private boolean defines(Stmt n, Value v, SootMethod method) throws Exception { //n定义了v吗
        Value defVal = getDefValue(n);
        if (defVal == null) { //如果到达定义n没有进行内存写入，n一定是Entry或Return
            throw new Exception("defines未处理的定义语句");
        }
        return v == defVal; //如果到达定义n对e进行了内存写入，返回true
    }
}
