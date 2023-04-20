package org.fastcheck;

import org.fastcheck.bool.Atom;
import org.fastcheck.bool.BoolExpr;
import org.fastcheck.tag.ASTNodeTag;
import org.fastcheck.tag.MethodTag;
import org.fastcheck.tag.SwitchTag;
import org.fastcheck.util.TwoLevelMap;
import org.fastcheck.vfg.VFGNode;
import soot.*;
import soot.JastAddJ.*;
import soot.jimple.IfStmt;
import soot.jimple.Stmt;
import soot.jimple.SwitchStmt;
import soot.tagkit.LineNumberTag;
import soot.tagkit.SourceFileTag;
import soot.tagkit.SourceLnPosTag;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.List;

public class PrintHtml {

    private static boolean printIOError = true;

    static Map<SootMethod, ArrayList<Code>> methodCodeMap = new HashMap<>();

    static TwoLevelMap<SourceFileTag, ASTNode, ArrayList<Code>> CodeMap = new TwoLevelMap<>();
    
    static Map<Stmt, Code> staticCodes = new HashMap<>();

    static TwoLevelMap<SourceFileTag, SourceLnPosTag, Code> staticCs = new TwoLevelMap<>();

    /* 打印html文件 */
    static void printHtml(Slice s, //切片s
                          List<BoolExpr> path, //路径
                          List<BoolExpr> originalLeakpath, //原始泄漏路径
                          Set<Atom> alltests, //所有的测试原子
                          boolean genPng) throws Exception {
        PrintStream ps = null;
        String filename = Options.OUTDIR + "/" + s.kind + "/site" + s.name() + ".html"; //文件路径

        try {
            ps = new PrintStream(Files.newOutputStream(Paths.get(filename)));
        }
        catch(IOException iex) {
            System.out.println("Could not write to file: " + filename);
            System.exit(1);
        }

        /* design is a table as follows
         * +---------+---------+
         * |      header       |
         * +---------+---------+
         * | code    | graph   |
         * |         | legend  |
         * +---------+---------+
         */

        //打印页眉
        ps.print("<html>\n<body>\n");
        ps.print("<table border=0>\n<tr>\n<td valign=top colspan=3>\n");
        ps.print("<h2> Site #"+s.name() + ": " + s.kind.dirname +
                " </h2>\n<hr><pre>\n");
        Stmt src = s.sourceSite; //切片的source点
//        staticCodes.clear();
        staticCs.clear();
        methodCodeMap.clear();
//        getCode(s.method); //为输出函数所在文件位置Location作准备
        ps.println(
                String.format(" Site #%-3s : ", s.name()) + fixString(PrintDot.trim(src))
                        + "\n Function  : " + fixString(s.method.toString())
                        + "\n Location  : File " +
                        (s.method.isStaticInitializer() ? ((SourceFileTag) src.getTag(SourceFileTag.NAME)).getAbsolutePath() : ((SourceFileTag) s.method.getTag(SourceFileTag.NAME)).getAbsolutePath())
                        + ", line " + src.getJavaSourceStartLineNumber()
                        + "\n Details   : " + s.kind.description
                        + "\n Path      : \n" + explainLeak(path));  //解释路径

        //分割线
        ps.print("</pre>\n</td>\n</tr>\n<tr><td colspan=3><hr></td></tr>");

        //打印代码
        ps.print("<tr><td valign=top><pre>\n");
        try {
            for (VFGNode n : s.nodes) { //对切片内的所有节点对应代码设置对应等级（SINK、SRC、STAT）
                Stmt cn = n.getCFGNode();
                if (cn != null)
                    setNode(n.getMethod(), cn, cn == src, n.isSink());
            }

            if (path != null)
                for (BoolExpr ci : path) { //对测试条件设置等级为TEST
                    Stmt stmt = ci.getTest();
                    int bn = ci.getBranchNum(); //条件的第几个分支
                    setTest(stmt, bn);
                }

//            for (Stmt stmt : staticCodes.keySet()) {
//                SourceLnPosTag sourceLnPosTag = (SourceLnPosTag) stmt.getTag(SourceLnPosTag.NAME);
//                SourceFileTag sourceFileTag = (SourceFileTag) stmt.getTag(SourceFileTag.NAME);
//                ps.printf("%-6s /* File %s, line %d */\n\n",
//                        "", (sourceFileTag).getAbsolutePath(), sourceLnPosTag.startLn()); //静态初始化语句所在的文件和行
//
//                ps.printf(staticCodes.get(stmt).format());
//                ps.println("\n");
//            }

            for (SourceFileTag sourceFileTag : staticCs.keySet()) {
                for (SourceLnPosTag sourceLnPosTag : staticCs.get(sourceFileTag).keySet()) {
                    ps.printf("%-6s /* File %s, line %d */\n\n",
                            "", sourceFileTag.getAbsolutePath(), sourceLnPosTag.startLn()); //静态初始化语句所在的文件和行
                    ps.printf(staticCs.get(sourceFileTag, sourceLnPosTag).format());
                    ps.println("\n");
                }
            }

            for (SootMethod method : methodCodeMap.keySet()) {
                SourceLnPosTag sourceLnPosTag = (SourceLnPosTag) method.getTag(SourceLnPosTag.NAME);
                SourceFileTag sourceFileTag = (SourceFileTag) method.getTag(SourceFileTag.NAME);
                ps.printf("%-6s /* File %s, line %d */\n\n",
                        "", (sourceFileTag).getAbsolutePath(), sourceLnPosTag.startLn()); //函数所在的文件和行

                for (Code code : methodCodeMap.get(method)) { //输出函数代码
                    ps.printf(code.format());
                }
                ps.println("\n");
            }

//            for (SourceFileTag sourceFileTag : CodeMap.keySet()) {
//                for (ASTNode astNode : CodeMap.get(sourceFileTag).keySet()) {
//                    int startLine = CompilationUnit.getLine(astNode.start());
//                    ps.printf("%-6s /* File %s, line %d */\n\n",
//                            "", sourceFileTag.getAbsolutePath(), startLine); //静态初始化语句所在的文件和行
//                    for (Code code : CodeMap.get(sourceFileTag, astNode)) { //输出函数代码
//                        ps.printf(code.format());
//                    }
//                    ps.println("\n");
//                }
//            }

        } catch (Exception e) {
            if (printIOError) {
                System.err.println("Error in printHtml: " + e.getMessage());
                e.printStackTrace();
                System.err.println("=> continuing ...");
                printIOError = false;
            }
        }

        //包含图片
        ps.print("</pre>\n</td><td></td><td valign=top>");
        if (genPng)
            ps.print("<img src=\"site" + s.name() +".png\"/>\n");
        //条件说明
        if (genPng && !alltests.isEmpty()) {
            ps.println("<pre>\n Legend of conditions: \n  ");
            PrintDot.printTxtLegend(alltests, ps);
            ps.println("</pre>\n");
        }
        ps.print("</td>\n</tr>\n");

        //附加信息
//        ps.print("<tr><td colspan=3><hr></td></tr>\n<tr>");
//        if (s.kind == Category.FREED_COND_LEAKED || !VFGraph.isSource(src)) //如果该切片的类型是条件泄漏 或者 src不是source调用点（src是对包装器函数的调用）
//            ps.print("<td colspan=3><h3>Additional Information</h3>\n");
//
//        if (!VFGraph.isSource(src))
//            printHistoryLinks(ps, src);
//
//        if (s.kind == Category.FREED_COND_LEAKED) {
//            ps.print("<pre>\n Before simplification \n" +
//                    explainLeak(originalLeakpath));
//            ps.print("</pre>");
//        }
//        ps.print("</td></tr>\n");

        //打印页尾
        ps.print("</table></body>\n</html>\n");
        ps.close();
    }

    /* 添加VFG节点对应的语句的源码，对其设置颜色，会调用highlightAST */
    private static void setNode(SootMethod method, Stmt stmt, boolean isSrc, boolean isSink) {
        if(isAccessorMethod(method))
            return;
        if (!(stmt instanceof IfStmt || stmt instanceof SwitchStmt)) {
            int level = Code.STAT; //一般语句的颜色
            if (isSrc)
                level = Code.SRC; //src的颜色
            else if (isSink)
                level = Code.SINK; //sink的颜色
            setLevel(method, stmt, level, null); //获取函数f的代码添加到code中，并高亮f内scn语句的颜色为color
//            SourceFileTag sourceFileTag = (SourceFileTag) method.getTag(SourceFileTag.NAME);
//            ASTNode methodDecl = null;
//            ASTNodeTag methodTag = (ASTNodeTag) method.getTag(ASTNodeTag.NAME);
//            if(methodTag != null)
//                methodDecl = (methodTag).getLocation();
//            ASTNode astNode = ((ASTNodeTag) stmt.getTag(ASTNodeTag.NAME)).getLocation();
//            if(astNode != null)
//                setLevel(sourceFileTag, methodDecl, astNode, level, null);
//            else {
////                if(stmt.getInvokeExprBox().getTag())
//            }
        }
    }

    /* 高亮语句sw的第branch个分支为TEST_COLOR，会调用highlightAST */
    private static void setTest(Stmt stmt, int branch) throws Exception {
        //所在的SootMethod
        MethodTag methodTag = (MethodTag) stmt.getTag(MethodTag.NAME);
        SootMethod method = methodTag.getMethod();
        if(isAccessorMethod(method))
            return;
//        SourceFileTag sourceFileTag = (SourceFileTag) method.getTag(SourceFileTag.NAME);
//        ASTNode methodDecl = ((ASTNodeTag) method.getTag(ASTNodeTag.NAME)).getLocation();
//        ASTNode astNode = ((ASTNodeTag) stmt.getTag(ASTNodeTag.NAME)).getLocation();
        if(stmt instanceof IfStmt){ //If分支
            setLevel(method, stmt, Code.TEST, branch == 1); //高亮test的ast
//            setLevel(sourceFileTag, methodDecl, astNode, Code.TEST, null);
        } else if(stmt instanceof SwitchStmt) { //Switch分支，需要对其test和对应的case进行高亮
            if(branch >= 0){
                SwitchStmt switchStmt = (SwitchStmt) stmt;

                SwitchTag switchTag = FastCheck.getSwitchTag(switchStmt);
                if (switchTag.isDefault(branch)) {
                    setLevel(method, switchTag.getTest(), Code.TEST, true); //高亮test
                    setLevel(method, switchTag.getDefaultCase(), Code.TEST, null); //高亮默认case
//                    setLevel(sourceFileTag, methodDecl, switchTag.getTest(), Code.TEST, true);
//                    setLevel(sourceFileTag, methodDecl, switchTag.getDefaultCase(), Code.TEST, null);
                } else {
                    ConstCase constCase = switchTag.getConstCase(branch);
                    if (constCase != null) {
                        setLevel(method, switchTag.getTest(), Code.TEST, false); //高亮test
                        setLevel(method, constCase, Code.TEST, null); //高亮对应的非默认case
//                        setLevel(sourceFileTag, methodDecl, switchTag.getTest(), Code.TEST, false); //高亮test
//                        setLevel(sourceFileTag, methodDecl, constCase, Code.TEST, null); //高亮对应的非默认case
                    } else {
                        throw new Exception("未找到SwitchStmt对应Case");
                    }
                }
            }
        }else {
            throw new Exception("未处理的分支语句");
        }
    }

    /* 判断一个函数是否是Java编译器生成的访问器函数 */
    public static boolean isAccessorMethod(SootMethod method) {
        String methodName = method.getName();
        if (!methodName.startsWith("set$") && !methodName.startsWith("get$")) {
            return false;
        }
        String[] parts = methodName.split("\\$");
        return parts.length >= 3 && parts[2].equals("access");
    }

    /* 高亮函数method内的语句stmt，设置颜色为color */
    private static void setLevel(SootMethod method, Stmt stmt, int level, Boolean isDefault) { //TODO：设置陈述语句及If语句，陈述语句可能在函数内也可能不在函数内，If语句一定在函数内
        SourceFileTag stmtSourceFileTag = (SourceFileTag) stmt.getTag(SourceFileTag.NAME); //所在的源文件
        SourceLnPosTag stmtSourceLnPosTag = (SourceLnPosTag) stmt.getTag(SourceLnPosTag.NAME); //所在的源文件位置
        if(method.isStaticInitializer()){ //如果stmt所在的ASTNode不在函数内
            getCode(stmt); //获取stmt的代码
            //对stmt进行高亮
//            Code code = staticCodes.get(stmt);
            Code code = staticCs.get(stmtSourceFileTag, stmtSourceLnPosTag);
            code.setLevel(level, isDefault);
        } else { //如果stmt所在的ASTNode在函数内
            getCode(method); //获取函数method的代码
            ArrayList<Code> codes = methodCodeMap.get(method);
            SourceLnPosTag methodSourceLnPosTag = (SourceLnPosTag) method.getTag(SourceLnPosTag.NAME);
            int base = stmtSourceLnPosTag.startLn() - methodSourceLnPosTag.startLn(); //在codes的起始索引
            for (int i = 0; i <= (stmtSourceLnPosTag.endLn() - stmtSourceLnPosTag.startLn()); i++) { //遍历与n相关的行，设置代码颜色
                Code code = codes.get(base + i);
                code.setLevel(level, isDefault);
            }
        }
    }

    private static void setLevel(SootMethod method, ASTNode astNode, int level, Boolean isdefalut){ //暂时只有SwitchStmt使用该函数，其他Stmt没有寻找ASTNode
        getCode(method); //获取函数method的代码
        ArrayList<Code> codes = methodCodeMap.get(method);
        SourceLnPosTag methodSourceLnPosTag = (SourceLnPosTag) method.getTag(SourceLnPosTag.NAME);
        int startLine = CompilationUnit.getLine(astNode.getStart());
        int endLine = CompilationUnit.getLine(astNode.getEnd());

        int base = startLine - methodSourceLnPosTag.startLn();
        for (int i = 0; i <= (endLine - startLine); i++) { //遍历与n相关的行，设置代码颜色
            Code code = codes.get(base + i);
            code.setLevel(level, isdefalut);
        }
    }

    private static void setLevel(SourceFileTag sourceFileTag, ASTNode methodDecl, ASTNode astNode, int level, Boolean isdefalut){
        if(methodDecl != null){ //astNode在函数methodDecl内
            int methodStart = methodDecl.start();
            int start = astNode.start();
            int end = astNode.end();

            int methodStartLine = CompilationUnit.getLine(methodStart);
            int startLine = CompilationUnit.getLine(start);
            int endLine = CompilationUnit.getLine(end);

            int base = startLine - methodStartLine;
            ArrayList<Code> codes = getCodes(sourceFileTag, methodDecl); //获取函数的代码
            for (int i = 0; i <= (endLine - startLine); i++) { //遍历与n相关的行，设置代码颜色
                Code code = codes.get(base + i);
                code.setLevel(level, isdefalut);
            }
        } else {
            ArrayList<Code> codes = getCodes(sourceFileTag, astNode);
            for (Code code : codes) {
                code.setLevel(level, isdefalut);
            }
        }
    }

    /* 获取stmt所在的ASTNode不在MethodDecl内的语句所对应的ASTNode */
    private static void getCode(Stmt stmt){
//        Code code = staticCodes.get(stmt);
        SourceFileTag sourceFileTag = (SourceFileTag) stmt.getTag(SourceFileTag.NAME);
        SourceLnPosTag sourceLnPosTag = (SourceLnPosTag) stmt.getTag(SourceLnPosTag.NAME);
        Code code = staticCs.get(sourceFileTag, sourceLnPosTag);
        if(code != null) return;

        try {
            File file = new File(sourceFileTag.getAbsolutePath());
            FileInputStream fis = new FileInputStream(file);
            InputStreamReader isr = new InputStreamReader(fis);
            BufferedReader in = new BufferedReader(isr);

            int startLine = sourceLnPosTag.startLn();

            String s;
            for(int i = 1; (s = in.readLine()) != null; i++) {
                if(i < startLine) continue;
                s = s.replace("<", "&lt;");
                s = s.replace("\t", "    ");
//                staticCodes.put(stmt, new Code(i, s));
                staticCs.put(sourceFileTag, sourceLnPosTag, new Code(i, s));
                break;
            }
        } catch (IOException e) {
            if (printIOError)
                System.err.println("IO error: " + e.getMessage());
            throw new RuntimeException("aborting printHtml");
        }
    }

    /* 从源文件中获取函数method的代码，放入methodCodeMap */
    private static void getCode(SootMethod method) { //获取函数fun的代码
        ArrayList<Code> codes = methodCodeMap.get(method);
        if(codes != null) return;

        codes = new ArrayList<Code>();
        methodCodeMap.put(method, codes);

        try {
            SourceLnPosTag sourceLnPosTag = (SourceLnPosTag) method.getTag(SourceLnPosTag.NAME);
            SourceFileTag sourceFileTag = (SourceFileTag) method.getTag(SourceFileTag.NAME);
            File file = new File(sourceFileTag.getAbsolutePath());
            FileInputStream fis = new FileInputStream(file);
            InputStreamReader isr = new InputStreamReader(fis);
            BufferedReader in = new BufferedReader(isr);
            int startLine = sourceLnPosTag.startLn(),
                    startCol = sourceLnPosTag.startPos(),
                    endLine = sourceLnPosTag.endLn(),
                    endCol = sourceLnPosTag.endPos();

            String s;
            for(int i = 1; (s = in.readLine()) != null; i++) {
                if (i < startLine) continue;
                if (i > endLine) break;
                if (i == startLine){
                    // 将字符串转换为字符数组
                    char[] charArray = s.toCharArray();
                    // 修改指定下标的字符为 '\t'
                    for(int j = 0; j < startCol - 1; j++){
                        charArray[j] = '\t';
                    }
                    // 将字符数组转换为字符串
                    s = new String(charArray);
                }
                if (i == endLine) s = s.substring(0, endCol);
                s = s.replace("<", "&lt;");
                s = s.replace("\t", "    ");
                codes.add(new Code(i, s));
            }
        }
        catch (IOException e) {
            if (printIOError)
                System.err.println("IO error: " + e.getMessage());
            throw new RuntimeException("aborting printHtml");
        }
    }

    /* 获取文件sourceFileTag内的astNode对应的代码 */
    private static ArrayList<Code> getCodes(SourceFileTag sourceFileTag, ASTNode astNode) {
        ArrayList<Code> codes = CodeMap.get(sourceFileTag, astNode);
        if(codes != null) return codes;

        codes = new ArrayList<Code>();
        CodeMap.put(sourceFileTag, astNode, codes);

        try {
            int start = astNode.getStart();
            int end = astNode.getEnd();

            File file = new File(sourceFileTag.getAbsolutePath());
            FileInputStream fis = new FileInputStream(file);
            InputStreamReader isr = new InputStreamReader(fis);
            BufferedReader in = new BufferedReader(isr);
            int startLine = CompilationUnit.getLine(start),
                    startCol = CompilationUnit.getColumn(start),
                    endLine = CompilationUnit.getLine(end),
                    endCol = CompilationUnit.getColumn(end);

            String s;
            for(int i = 1; (s = in.readLine()) != null; i++) {
                if (i < startLine) continue;
                if (i > endLine) break;
                if (i == startLine){
                    // 将字符串转换为字符数组
                    char[] charArray = s.toCharArray();
                    // 修改指定下标的字符为 '\t'
                    for(int j = 0; j < startCol - 1; j++){
                        charArray[j] = '\t';
                    }
                    // 将字符数组转换为字符串
                    s = new String(charArray);
                }
                if (i == endLine) s = s.substring(0, endCol);
                s = s.replace("<", "&lt;");
                s = s.replace("\t", "    ");
                codes.add(new Code(i, s));
            }
            return codes;
        } catch (IOException e) {
            if (printIOError)
                System.err.println("IO error: " + e.getMessage());
            throw new RuntimeException("aborting printHtml");
        }
    }

    /* 解释路径 */
    private static String explainLeak(List<BoolExpr> path){
        if (path == null || path.isEmpty())
            return "";

        StringBuilder s = new StringBuilder();
        for (BoolExpr be : path)
            s.append(be.longMessage(false));
        return s.toString();
    }

    /* 修复字符串，使其在html中正确表达 */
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
}
