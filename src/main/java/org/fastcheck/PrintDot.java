package org.fastcheck;

import org.fastcheck.bool.Atom;
import org.fastcheck.bool.BoolExpr;
import org.fastcheck.vfg.*;
import soot.Value;
import soot.jimple.Expr;
import soot.jimple.Stmt;
import soot.util.cfgcmd.CFGGraphType;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.Set;

public class PrintDot {
    public static void printDot(PrintStream ps, Slice s, VFGNode v, Set<Atom> allExpr) { //ps输出流，切片，节点，测试原子
        printLabel(v,
                s != null && s.source == v,
                ps,
                v.getCFGNode(),
                v.accept(new NodePrint(), null),
                !Options.printFW || s.inSlice(v)); //打印节点
        printEdges(v, ps, s, allExpr); //打印出边
    }


    static void printLabel(VFGNode vn, boolean issource, PrintStream ps, Stmt n, Value v, boolean inslice) {
        String color = "fillcolor=white";
        if (n != null && VFGraph.isSourceCall(n)) //source节点边框颜色是红色，填充颜色是白灰
            color = "color=red, fillcolor=white";
        else if (issource) //
            color = "color=red, fillcolor=lightgrey";
        else if (vn.isSink() && (vn instanceof ReturnNode)) //分配器的返回是绿色，填充颜色是白灰
            color = "color=green, fillcolor=lightgrey";
        else if (vn.isSink()) //sink节点是绿色，填充颜色是白色
            color = "color=green, fillcolor=white";
        else if (vn instanceof RegionNode) //区域节点颜色是品红，填充颜色是白色
            color = "color=magenta, fillcolor=white";

        if (vn instanceof AssignNode)
            assert v == vn.getCFGNode().getDefBoxes().get(0).getValue();
        if (vn instanceof ReturnNode)
            assert v == vn.getCFGNode().getUseBoxes().get(0).getValue();

        String expr = (!((vn instanceof RegionNode) || (vn instanceof ParamAtCall)) ?
                "" : v + ((vn instanceof RegionNode) ? "(region)" : "") + " @ "); //如果是区域节点，vn的标记为 代表表达式(region)@


        ps.println("n" + vn.id
                        + " [label=<<table border=\"0\" cellspacing=\"0\" cellpadding=\"0\"" //节点vn的内容是放在表格中的，表格边框宽度为0，单元格间距为0，单元格填充为0
                        + (inslice ? "" : " color=\"grey\"")
                        + "><tr><td>" + PrintDot.fixString(expr)
                        + ((n == null) ? " ? " : PrintDot.fixString(PrintDot.trim(n)))
                        + "</td></tr><tr><td><font point-size=\"10\" color=\"#666666\">"
                        + (vn.getMethod() == null ? " " : PrintDot.fixString(vn.getMethod().getSignature()))
//                        + " " + ((n == null) ? "" :PrintDot.location(n,false)) //CFG节点所在的代码位置
                        + "</font></td></tr></table>>, shape=rectangle, style=filled," //形状
                        + color + "];" //颜色
        );
    }



    public static void printEdges(VFGNode v, PrintStream ps, Slice s, Set<Atom> allExpr) { //打印节点v的出边
        if (!v.isSink())
            for (VFGNode t : v.succs) //v的所有后继节点
                if (s == null || Options.printFW || s.inSlice(t)) { //TODO：什么情况下 s == null
                    /* get tests for legend */
                    BoolExpr b = v.guards.get(t); //到v的卫兵b
//                    if (allExpr != null && b != null)
//                        allExpr.addAll(b.getAtoms()); //添加b的所有原子到allExpr中

                    /* print edge  */
                    ps.println("n" + v.id + " -> " + "n" + t.id + // v -> n
                            ((v instanceof ParamAtCall) ? "[color=blue];" : //如果v是调用节点，边是蓝色
                                    ((v instanceof ReturnNode) ? "[color=red];" : //如果v是返回节点，边是红色
                                            "[label=\"[" + PrintDot.fixString(b.toString()) + "]\"];")));// 为边注释卫兵b
                }
    }


    static String fixString(String s) {
        if (s == null)
            return null;

        return s.
                replace("\\\"","\\'").
                replace("\"", "\\'").
                replace("&amp;","&").
                replace("&","&amp;").
                replace(">","&gt;").
                replace("<", "&lt;");
    }

    public static String trim(Stmt n) {
        return n.toString().trim();
    }

    static class NodePrint implements VFGNode.VFGNodeVisitor<Object,Value> {

        public Value visit(AssignNode n, Object in) {
            return n.getDef();
        }

        public Value visit(SinkNode n, Object in) {
            return n.getSinkValue();
        }

        public Value visit(ParamAtCall n, Object in) {
            return n.getArg();
        }

        public Value visit(ParamAtEntry n, Object in) {
            return n.getPar();
        }

        public Value visit(RegionNode n, Object in) {
            return n.getRep();
        }

        public Value visit(ReturnNode n, Object in) {
            return n.getRetVal();
        }
    }
}
