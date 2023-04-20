package org.fastcheck;

import org.fastcheck.bool.Atom;
import org.fastcheck.bool.BoolExpr;
import org.fastcheck.tag.MethodTag;
import org.fastcheck.vfg.*;
import soot.SootClass;
import soot.SootMethod;
import soot.Value;
import soot.jimple.InvokeExpr;
import soot.jimple.Stmt;
import soot.tagkit.SourceFileTag;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;

public class PrintDot {

    /* 打印整个VFG */
    public static void printFullDot(VFGraph graph) {
        /* printing */
        String fname = Options.OUTDIR + "/graph"; //文件路径（不带后缀）
        try {
            PrintStream ps = new PrintStream(Files.newOutputStream(Paths.get(fname + ".dot")));
            ps.println("digraph alltogether { ");
            ps.println("  node[fontsize=12];");
            ps.println("  graph[center = true];");

            for (VFGNode n : graph.nodes.threeFinalValues()){
                printDot(graph, ps, null, n, null);
            }
            for (VFGNode n : graph.regions.values()){
                printDot(graph, ps, null, n, null);
            }


            ps.println("} ");
            ps.close();
            generatePNG(fname);
        } catch(IOException iex) {
            System.out.println(" problem writting dot file");
        }
    }

    /* 打印VFG中的切片s */
    static void printDot(VFGraph graph, Slice s, Set<Atom> alltests){
        String fname = Options.OUTDIR + "/" + s.kind + "/site" + s.name(); //文件路径（不带后缀）

        try {
            PrintStream ps = new PrintStream(Files.newOutputStream(Paths.get(fname + ".dot")));
            /* print dot header */
            ps.println("digraph case" + s.name() + " { ");
            /* NOTE: removed page size to generate normal size PNG pictures */
            ps.println("    rankdir=TD;");
            ps.println("    node[fontsize=12,font=courier,height=0.2];");
            ps.println("    edge[fontsize=10,font=courier];");
            ps.println("    graph[center = true,color=white,fontsize=10,font=courier,height=0.2,fontcolor=gray];");

            for (VFGNode tp :
                    (Options.printallVFG ? graph.nodes.threeFinalValues() : //如果要打印所有VFG节点，遍历VFG图的所有节点（可能有重复），否则
                            (Options.printFW ? s.reachable : s.nodes))) //如果要打印正向切片，遍历source可达的所有节点，否则只遍历切片内的节点
                printDot(graph, ps, s, tp, alltests); //输出流ps，切片s，VFG节点tp，


            ps.println("} ");
            ps.close();
            generatePNG(fname);
        } catch(IOException iex) {
            System.out.println(" problem writting dot file");
        }
    }

    /* 打印VFG中切片s中的节点v的节点和出边 */
    static void printDot(VFGraph graph, PrintStream ps, Slice s, VFGNode v, Set<Atom> allExpr) { //VFG，输出流，切片，节点，测试原子
        boolean isSource = false;
        for (Set<Slice> sliceSet : FastCheck.producers.values())
            for (Slice slice : sliceSet)
                if (slice.source == v) {
                    isSource = true;
                    break;
                }
        printLabel(ps, graph, v, isSource,
                !Options.printFW || s.inSlice(v)); //打印节点
        printEdges(ps, graph, s, v, allExpr); //打印出边
    }

    /* 打印节点vn */
    static void printLabel(PrintStream ps, VFGraph graph, VFGNode vn, boolean issource, boolean inslice) {
        Stmt n = vn.getCFGNode();
        Value v = vn.accept(new NodePrint(), null);

        String color = "fillcolor=white";
        if (n != null && graph.isSourceCall(n) && vn instanceof AssignNode)
            color = "color=" + Code.SRC_COLOR + ", fillcolor=white";
        else if (issource)
            color = "color=" + Code.SRC_COLOR + ", fillcolor=lightgrey";
        else if (vn.isSink() && (vn instanceof ReturnNode))
            color = "color=" + Code.SINK_COLOR + ", fillcolor=lightgrey";
        else if (vn.isSink())
            color = "color=" + Code.SINK_COLOR + ", fillcolor=white";
        else if (vn instanceof RegionNode)
            color = "color=" + "magenta" +", fillcolor=white";

        if (vn instanceof AssignNode)
            assert v == vn.getCFGNode().getDefBoxes().get(0).getValue();
        if (vn instanceof ReturnNode)
            assert v == vn.getCFGNode().getUseBoxes().get(0).getValue();

        String expr = (!((vn instanceof RegionNode) || (vn instanceof ParamAtCall)) ?
                "" : v + ((vn instanceof RegionNode) ? "(region)" : "") + " @ "); //如果是区域节点，vn的标记为 代表表达式(region)@


        ps.println("n" + vn.id
                + " [label=<<table border=\"0\" cellspacing=\"0\" cellpadding=\"0\"" //节点vn的内容是放在表格中的，表格边框宽度为0，单元格间距为0，单元格填充为0
                + (inslice ? "" : " color=\"grey\"")
                + ">"
                + "<tr><td>"
                + PrintDot.fixString(expr) + ((n == null) ? " ? " : PrintDot.fixString(PrintDot.trim(n)))
                + "</td></tr>\n"
                + getLocation(vn)
                + "</table>>, shape=rectangle, style=filled," //形状
                + color + "];" //颜色
        );
    }

    public static String getLocation(VFGNode vn){
        StringBuilder toReturn = new StringBuilder();
        if(vn instanceof RegionNode){
            RegionNode regionNode = (RegionNode) vn;
            Map<SootMethod, Set<Stmt>> where = regionNode.getwhere();
            for (SootMethod method : where.keySet()) {
                toReturn.append("<tr><td><font point-size=\"10\" color=\"#666666\">");
                toReturn.append(PrintDot.fixString(method.getSignature())).append(" :");
                toReturn.append("</font></td></tr>\n");
                for (Stmt stmt : where.get(method)) {
                    toReturn.append("<tr><td><font point-size=\"10\" color=\"#666666\">");
                    toReturn.append(PrintDot.fixString(stmt.toString()));
                    toReturn.append("</font></td></tr>\n");
                }
            }
        } else {
            toReturn.append("<tr><td><font point-size=\"10\" color=\"#666666\">");
            toReturn.append(PrintDot.fixString(vn.getMethod().getSignature()));
            toReturn.append("    ").append(location(vn.getCFGNode()));
            toReturn.append("</font></td></tr>\n");
        }

        return toReturn.toString();
    }

    /* 打印节点v的出边 */
    public static void printEdges(PrintStream ps, VFGraph graph, Slice s, VFGNode v, Set<Atom> allExpr) { //打印节点v的出边
        if (!v.isSink())
            for (VFGNode t : v.succs) //v的所有后继节点
                if (s == null || Options.printFW || s.inSlice(t)) { //TODO：什么情况下 s == null
                    //获取test说明
                    BoolExpr b = v.guards.get(t); //到v的卫兵b
                    if (allExpr != null && b != null)
                        allExpr.addAll(b.getAtoms()); //添加b的所有原子到allExpr中

                    //蓝色代表非包装器函数的调用边
                    //红色代表非包装器函数的返回边
                    //绿色代表包装器函数的边
                    //如果没有颜色，且边的任何一端都不是区域，则添加条件标签
                    String colorOrLabel = "";
                    if(v instanceof ParamAtCall){
                        if(!((ParamAtCall) v).isWrapper){
                            colorOrLabel = "[color=blue];";
                        } else {
                            colorOrLabel = "[color=green];";
                        }
                    } else if (v instanceof ReturnNode){
                        colorOrLabel = "[color=red];";
                    } else if (v instanceof RegionNode){
                        if(graph.isWrapperCall(t.getCFGNode())){
                            colorOrLabel = "[color=green];";
                        }
                    }

                    if(colorOrLabel.equals("") && !(v instanceof RegionNode || t instanceof RegionNode)){
                        colorOrLabel = "[label=\"[" + PrintDot.fixString(b.toString()) + "]\"];";
                    }

                    //打印边
                    ps.println("n" + v.id + " -> " + "n" + t.id + colorOrLabel);
                }
    }

    public static String location(Stmt stmt) {
        String location = "";
        MethodTag methodTag = (MethodTag) stmt.getTag(MethodTag.NAME);
        if(methodTag != null){
            SootClass declaringClass = methodTag.getMethod().getDeclaringClass();
            SourceFileTag sourceFileTag = (SourceFileTag) declaringClass.getTag(SourceFileTag.NAME);
            if(sourceFileTag != null){
                String sourceFile = sourceFileTag.getSourceFile();
                location += sourceFile;
                return location + ", line " + stmt.getJavaSourceStartLineNumber();
            }
        }
        return location;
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

    static void printTxtLegend(Set<Atom> allExpr, PrintStream ps){
        String[] arr = new String[allExpr.size()];
        int i = 0;
        for (Atom a : allExpr)
            arr[i++] = String.format("   %-5s: %s", a, a.longMessage(false));
        Arrays.sort(arr);
        for (String a : arr)
            ps.print(a);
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

    public static void generatePNG(Slice s) {
        generatePNG(Options.OUTDIR + "/" + s.kind + "/site" + s.name());
    }

    public static void generatePNG(String fname) {
        try {
            Process p = Runtime.getRuntime().exec("dot -Tpng  " +
                    fname + ".dot -o " +
                    fname + ".png");
            try {
                int c = p.waitFor();
                if (c != 0) {
                    System.err.println("WARN: proc exit code: " + c);
                    String si;
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(p.getInputStream()));
                    while ((si = br.readLine()) != null) {
                        System.out.println(si);
                    }
                }

            } catch (InterruptedException ex) {
                System.err.println("Exception while closing down proc: "
                        + ex.getMessage());
                ex.printStackTrace(System.err);
            }
        } catch (Exception e) {
            System.err.println("Couldn't run dot to generate png file");
            e.printStackTrace();
            System.exit(0);
        }
    }
}