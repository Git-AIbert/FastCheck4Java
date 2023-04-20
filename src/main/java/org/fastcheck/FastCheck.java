package org.fastcheck;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

import org.fastcheck.sourceSink.EasyTaintConfig;
import org.fastcheck.sourceSink.EasyTaintWrapper;
import org.fastcheck.tag.ASTNodeTag;
import org.fastcheck.tag.MethodTag;
import org.fastcheck.tag.SwitchTag;
import org.fastcheck.vfg.VFGraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soot.*;
import soot.JastAddJ.*;
import soot.jimple.infoflow.entryPointCreators.DefaultEntryPointCreator;
import soot.jimple.infoflow.entryPointCreators.IEntryPointCreator;
import soot.jimple.spark.SparkTransformer;
import soot.jimple.toolkits.callgraph.CallGraph;
import soot.jimple.toolkits.callgraph.Edge;
import soot.options.Options;
import soot.options.SparkOptions;
import soot.tagkit.SourceFileTag;
import soot.tagkit.SourceLnPosTag;
import soot.toolkits.graph.ExceptionalUnitGraph;
import soot.util.queue.QueueReader;

import static org.fastcheck.Options.OUTDIR;
import static soot.SootClass.BODIES;


public class FastCheck {
    protected final Logger logger = LoggerFactory.getLogger(getClass());
//    protected static String appPath = "target/classes";

    EasyTaintConfig easyTaintConfig;
    EasyTaintWrapper easyTaintWrapper;
    public static Set<SootMethod> reachableMethods = new HashSet<>();
    public static CFGInfo cfgInfo = new CFGInfo();
    VFGraph graph;
    GraphAnalyzer analyzer;

    static Map<SootMethod, Set<Slice>> producers = new HashMap<SootMethod, Set<Slice>>();
    static Set<SootMethod> consumers = new HashSet<SootMethod>();


    public static void main(String[] args) throws Exception {
        String appPath = "src/main/java";
        String libPath = System.getProperty("java.home") + File.separator + "lib" + File.separator + "rt.jar";
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<org.testCase.ArrayTaint: void main(java.lang.String[])>");
        List<String> sources = new ArrayList<>();
        sources.add("<org.testCase.SourceSink: java.lang.String source()>");
        sources.add("<org.testCase.SourceSink: java.lang.String sourceAndSink(java.lang.String,java.lang.String)>");
        List<String> sinks = new ArrayList<>();
        sinks.add("<org.testCase.SourceSink: void sink(java.lang.String)>");
        sinks.add("<org.testCase.SourceSink: void sink(java.lang.String,int)>");
        sinks.add("<org.testCase.SourceSink: void sink(java.lang.String,java.lang.String)>");
        sinks.add("<org.testCase.SourceSink: java.lang.String sourceAndSink(java.lang.String,java.lang.String)>");

        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
    }

    public FastCheck() {
        this(true);
    }

    public FastCheck(boolean useTaintWrapper) {
        if(useTaintWrapper){
            try {
                this.easyTaintWrapper = EasyTaintWrapper.getDefault();
            } catch (IOException e) {
                System.err.println("Could not initialized Taintwrapper:");
                e.printStackTrace();
            }
        }
    }

    public void run(String appPath, String libPath, List<String> entryPoints, List<String> sources, List<String> sinks) throws Exception {
        this.run(appPath, libPath, new DefaultEntryPointCreator(entryPoints), new EasyTaintConfig(sources, sinks));
    }

    public void run(String appPath, String libPath, IEntryPointCreator entryPointCreator, EasyTaintConfig taintConfig) throws Exception {

        //初始化soot
        initializeSoot(appPath, libPath, entryPointCreator.getRequiredClasses());
        SootMethod dummyMainMethod = entryPointCreator.createDummyMain();
        Scene.v().setEntryPoints(Collections.singletonList(dummyMainMethod));
        //污点配置
        this.easyTaintConfig = taintConfig;
        //指针分析
        setSparkPointsToAnalysis();
        //计算CFG
        computeCFG();
        //找到函数以及语句的源文件位置
        addMethodTag();
        //为Stmt添加Tag
        addStmtTag();
        //构造值流图
        graph = new VFGraph(easyTaintConfig, easyTaintWrapper);
        graph.constructUnguardedGraph();
        //准备输出目录
        prepareOutputFiles();
        //对值流图进行分析
        analyzer = new GraphAnalyzer();
        analyzer.findAndPrintLeaks(graph);
        //输出值流图
        PrintDot.printFullDot(graph);
    }

    public int[] getCounts(){
        return analyzer.getCounts();
    }

    protected void initializeSoot(String appPath, String libPath, Collection<String> classes) {
        // 重置soot
        logger.info("Resetting Soot...");
        G.reset(); //重新设置G
        Options.v().set_no_bodies_for_excluded(true);
        Options.v().set_allow_phantom_refs(true);
        Options.v().set_output_format(Options.output_format_none);
        Options.v().set_soot_classpath(appendClasspath(appPath, libPath));
        Options.v().setPhaseOption("jb.ulp", "off");
        Options.v().set_src_prec(Options.src_prec_java);

        // 设置调用图算法
//        Options.v().setPhaseOption("cg.spark", "on");
//        Options.v().setPhaseOption("cg.spark", "string-constants:true");
        Options.v().set_whole_program(true);
//        Options.v().setPhaseOption("cg", "trim-clinit:false");

        // 加载所有参数类
        for (String className : classes)
            Scene.v().addBasicClass(className, BODIES); //添加参数类
        Scene.v().loadNecessaryClasses(); //按照Options中的配置加载必要的类
        logger.info("Basic class loading done.");

        boolean hasClasses = false;
        for (String className : classes) {
            SootClass c = Scene.v().forceResolve(className, BODIES); //强制解析参数类
            if (c != null) {
                c.setApplicationClass(); //将c设置为应用类
                if (!c.isPhantomClass() && !c.isPhantom())
                    hasClasses = true;
            }
        }
        if (!hasClasses) {
            logger.error("Only phantom classes loaded, skipping analysis...");
            return;
        }
    }

    private String appendClasspath(String appPath, String libPath) {
        String s = (appPath != null && !appPath.isEmpty()) ? appPath : "";

        if (libPath != null && !libPath.isEmpty()) {
            if (!s.isEmpty())
                s += File.pathSeparator;
            s += libPath;
        }
        return s;
    }

    static void setSparkPointsToAnalysis() {
        System.out.println("[spark] Starting analysis ...");

        HashMap opt = new HashMap();
        opt.put("enabled","true");
        opt.put("verbose","true");
        opt.put("propagator","worklist");
        opt.put("simple-edges-bidirectional","true");
        opt.put("on-fly-cg","true");
        opt.put("set-impl","hybrid");
//        opt.put("set-impl","double");
//        opt.put("double-set-old","hybrid");
//        opt.put("double-set-new","hybrid");

//        opt.put("ignore-types","false");
//        opt.put("force-gc","false");
//        opt.put("pre-jimplify","false");
//        opt.put("vta","true");
//        opt.put("rta","true");
//        opt.put("field-based","false");
//        opt.put("types-for-sites","true");
//        opt.put("merge-stringbuffer","true");
//        opt.put("string-constants","false");
//        opt.put("simulate-natives","true");
//        opt.put("simplify-offline","false");
//        opt.put("simplify-sccs","true");
//        opt.put("ignore-types-for-sccs","false");
//        opt.put("dump-html","false");
//        opt.put("dump-pag","false");
//        opt.put("dump-solution","false");
//        opt.put("topo-sort","false");
//        opt.put("dump-types","true");
//        opt.put("class-method-var","true");
//        opt.put("dump-answer","false");
//        opt.put("add-tags","false");
//        opt.put("set-mass","false");

        SparkTransformer.v().transform("",opt);

        System.out.println("[spark] Done!");
    }

    void computeCFG(){
        Collection<SootClass> app = Scene.v().getApplicationClasses();
        CallGraph callGraph = Scene.v().getCallGraph();
        //TODO:
        Set<SootMethod> callees = new HashSet<>();
        for (Edge edge : callGraph) {
            callees.add(edge.src());
            callees.add(edge.tgt());
        }
//        reachableMethods.addAll(callees);
//        QueueReader<MethodOrMethodContext> methods = Scene.v().getReachableMethods().listener();
//        while (methods.hasNext()){
//            SootMethod method = (SootMethod)methods.next();
//            if(!method.hasActiveBody() && !method.isNative()){
//                SootClass clazz = method.getDeclaringClass();
//                clazz.setApplicationClass();
//                Scene.v().addBasicClass(clazz.getName(), BODIES);
////                method.retrieveActiveBody();
//            }
//        }
//
//        Scene.v().loadNecessaryClasses();
        for (SootClass sc : app) {
            for (SootMethod method : sc.getMethods()) {
                if(callGraph.edgesInto(method).hasNext()
                    /*&& !easyTaintConfig.isTransferMethod(method) && !easyTaintConfig.isSinkMethod(method) &&
                    easyTaintWrapper.getMethodWrapType(method) == EasyTaintWrapper.MethodWrapType.NotRegistered*/){
                    reachableMethods.add(method);
                }
            }
        }
        for (SootMethod method : reachableMethods) {
            //生成控制流图
            ExceptionalUnitGraph cfg = cfgInfo.getCFG(method);
            if(cfg == null){
                if(method.hasActiveBody()){
                    cfg = new ExceptionalUnitGraph(method.getActiveBody());
                    cfgInfo.addCFG(method, cfg);
                }
            }
        }
    }

    private static void addMethodTag(){
        Program program = SootResolver.v().getProgram();
        int numCompilationUnit = program.getNumCompilationUnit();
        for(int i = 0; i < numCompilationUnit; i++){
            CompilationUnit compilationUnit = program.getCompilationUnit(i);
            for (TypeDecl typeDecl : compilationUnit.getTypeDeclList()) {
                if(typeDecl instanceof ClassDecl){ //类定义
                    ClassDecl classDecl = (ClassDecl) typeDecl;
                    addMethodTag(classDecl);
                }
            }
        }
    }

    public static void addMethodTag(ClassDecl classDecl){
        SootClass sootClass = classDecl.getSootClassDecl();

        SourceFileTag sourceFileTag = (SourceFileTag) sootClass.getTag(SourceFileTag.NAME);

        SootMethod clinit = sootClass.getMethodByNameUnsafe("<clinit>");
        if(clinit != null && clinit.hasActiveBody())
            for (Unit unit : clinit.getActiveBody().getUnits()) {
                soot.jimple.Stmt stmt = (soot.jimple.Stmt) unit;
                stmt.addTag(sourceFileTag);
            }

        for (BodyDecl bodyDecl : classDecl.getBodyDecls()) {
            SootMethod sootMethod = null;
            int start = -1, end = -1;
//            if(bodyDecl instanceof FieldDeclaration){
//                FieldDeclaration fieldDeclaration = (FieldDeclaration) bodyDecl;
//                if(fieldDeclaration.isStatic()){ //对应静态初始化器<clinit>中的函数
//                    SootMethod clinit = sootClass.getMethodByName("<clinit>");
//                    if(!clinit.hasActiveBody()) continue;
//                    for (Unit unit : clinit.getActiveBody().getUnits()) {
//                        soot.jimple.Stmt stmt = (soot.jimple.Stmt) unit;
//                        stmt.addTag(sourceFileTag);//找到其对应的文件路径
//                    }
//                }
//            } else
            if(bodyDecl instanceof MethodDecl) { //函数定义
                MethodDecl methodDecl = (MethodDecl) bodyDecl;
                sootMethod = methodDecl.sootMethod;
                start = methodDecl.getStart();
                end = methodDecl.getEnd();
            } else if(bodyDecl instanceof ConstructorDecl){
                ConstructorDecl constructorDecl = (ConstructorDecl) bodyDecl;
                sootMethod = constructorDecl.sootMethod;
                start = constructorDecl.getStart();
                end = constructorDecl.getEnd();
            }
            if(sootMethod == null)
                continue;

            int startLine = CompilationUnit.getLine(start);
            int startCol = CompilationUnit.getColumn(start);
            int endLine = CompilationUnit.getLine(end);
            int endCol = CompilationUnit.getColumn(end);

            sootMethod.addTag(sourceFileTag); //函数所在源文件
            sootMethod.addTag(new SourceLnPosTag(startLine, endLine, startCol, endCol)); //函数在源文件中的位置
        }

        for (Object nestedType : classDecl.nestedTypes()) {
            if(nestedType instanceof ClassDecl){ //获取内部类
                addMethodTag((ClassDecl)nestedType);
            }
        }
    }

    static void addStmtTag(){
        for( SootMethod method : reachableMethods){
            //为每个stmt添加methodTag
            if(method.hasActiveBody())
                for (Unit unit : method.getActiveBody().getUnits()) {
                    unit.addTag(new MethodTag(method));
                }
        }
    }

    public static SwitchTag getSwitchTag(soot.jimple.SwitchStmt switchStmt){
        SwitchTag switchTag = (SwitchTag) switchStmt.getTag(SwitchTag.NAME);
        if(switchTag == null){
            //对应的ASTNode
            ASTNodeTag astNodeTag = (ASTNodeTag) switchStmt.getTag(ASTNodeTag.NAME);
            soot.JastAddJ.SwitchStmt astSwitchStmt = (soot.JastAddJ.SwitchStmt)astNodeTag.getLocation();
            //对应的Expr
            soot.JastAddJ.Expr test = astSwitchStmt.getExpr();
            //对应的Block
            soot.JastAddJ.Block switchBlock = astSwitchStmt.getBlock();
            //DefaultCase
            DefaultCase defaultCase = null;
            if(switchStmt.getDefaultTarget() != null){
                defaultCase = astSwitchStmt.defaultCase();
            }
            //ConstCase
            ArrayList<ConstCase> constCases = new ArrayList<>();
            for (int j = 0; j < switchBlock.getNumStmt(); j++){
                soot.JastAddJ.Stmt blockStmt = switchBlock.getStmt(j);
                if(blockStmt instanceof ConstCase){
                    ConstCase constCase = (ConstCase) blockStmt;
//                    int caseValue = constCase.getValue().constant().intValue();
//                    Constant constant = constCase.getValue().constant();
//                    Method intValueMethod = Constant.class.getDeclaredMethod("intValue");
//                    intValueMethod.setAccessible(true);
//                    caseValue = (int) intValueMethod.invoke(constant);
                    constCases.add(constCase);
                }
            }
            //对ConstCase进行排序
            constCases.sort(new Comparator<ConstCase>() {
                @Override
                public int compare(ConstCase o1, ConstCase o2) {
                    return o1.getValue().constant().intValue() - o2.getValue().constant().intValue();
                }
            });
            //创建SwitchTag
            switchTag = new SwitchTag(test, defaultCase, constCases);
            switchStmt.addTag(switchTag);
        }
        return switchTag;
    }

    private static void prepareOutputFiles() {
        prepareDir(OUTDIR);

        for (GraphAnalyzer.Category w : GraphAnalyzer.Category.values())
            prepareDir(OUTDIR + System.getProperty("file.separator") + w.dirname);
    }

    private static void prepareDir(String name) {
        File f = new File(name);
        if (!f.exists()) {
            if (!f.mkdir())
                System.out.println("Couldn't create '" + name
                        + "' dir... quiting...");
        } else
            for (File fi : f.listFiles())
                fi.delete();
    }
}
