package org.fastcheck;

import java.io.File;
import java.util.*;

import org.fastcheck.analysis.ReachingDefAnalysis;
import org.fastcheck.vfg.VFGraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soot.*;
import soot.jimple.*;
import soot.jimple.infoflow.entryPointCreators.DefaultEntryPointCreator;
import soot.jimple.infoflow.entryPointCreators.IEntryPointCreator;
import soot.jimple.spark.SparkTransformer;
import soot.jimple.spark.pag.Node;
import soot.jimple.spark.sets.DoublePointsToSet;
import soot.jimple.spark.sets.EmptyPointsToSet;
import soot.jimple.spark.sets.HybridPointsToSet;
import soot.jimple.spark.sets.P2SetVisitor;
import soot.options.Options;
import soot.toolkits.graph.BriefUnitGraph;

public class Main {
    protected final Logger logger = LoggerFactory.getLogger(getClass());
    protected static String appPath = "src/main/java";
    protected static String libPath = System.getProperty("java.home") + File.separator + "lib" + File.separator + "rt.jar";

    protected static String classname = "org.testCase.StringAppend";

    protected static List<String> entryPoints = new ArrayList<String>();
    protected static final String entry_point = "<"+classname+": void main(java.lang.String[])>";

    public static TaintConfig taintConfig;
//    public static FastSourceSinkManager sourceSinkManager;
    static ReachingDefAnalysis reachDef;
    static VFGraph graph;
    public static CFGInfo cfgInfo;

    static Map<SootMethod, Set<Slice>> producers = new HashMap<SootMethod, Set<Slice>>();
    static Set<SootMethod> consumers = new HashSet<SootMethod>();

    protected SootMethod dummyMainMethod;
    protected Collection<SootMethod> additionalEntryPointMethods;
    protected static Set<Local> localSet= new HashSet<Local>();
    protected static Set<StaticFieldRef> staticFieldRefSet = new HashSet<StaticFieldRef>();
    protected static Set<InstanceFieldRef> instanceFieldRefSet = new HashSet<InstanceFieldRef>();
    protected static Set<ArrayRef> arrayRefSet = new HashSet<ArrayRef>();

    static {
        entryPoints.add(entry_point);
    }

    static public void main(String[] args) throws Exception {
        Main main = new Main();
        main.run();
    }

    public void run() throws Exception {
        //入口点
        IEntryPointCreator entryPointCreator = new DefaultEntryPointCreator(entryPoints);
//        ISourceSinkManager sourcesSinks = new DefaultSourceSinkManager(org.fastcheck.Options.sourceNames, org.fastcheck.Options.sinkNames);
        //源汇点管理器
//        sourceSinkManager = new FastSourceSinkManager(org.fastcheck.Options.sourceNames, org.fastcheck.Options.sinkNames);

        //初始化soot
        initializeSoot(appPath, libPath, entryPointCreator.getRequiredClasses());
        taintConfig = TaintConfig.readConfig(org.fastcheck.Options.taintConfig);
        //管理器初始化
//        sourceSinkManager.initialize();
        //指针分析
        setSparkPointsToAnalysis();
        //实例化VFG图
        graph = new VFGraph();
        cfgInfo = new CFGInfo();
        //保存CFG
        computeCFG();
        //构造值流图
        constructUnguardedGraph();
        //对值流图进行分析
        GraphAnalyzer.findAndPrintLeaks(graph);
        //输出值流图
        graph.printFullDot();


        this.dummyMainMethod = entryPointCreator.createDummyMain();
        this.additionalEntryPointMethods = entryPointCreator.getAdditionalMethods();
        Scene.v().setEntryPoints(Collections.singletonList(dummyMainMethod)); //将虚拟主函数设置为为scene的入口点

//        runAnalysis(sourcesSinks, null);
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
        Options.v().setPhaseOption("cg.spark", "on");
        Options.v().setPhaseOption("cg.spark", "string-constants:true");
        Options.v().set_whole_program(true);
        Options.v().setPhaseOption("cg", "trim-clinit:false");

        // 加载所有入口点类及其主体
        for (String className : classes)
            Scene.v().addBasicClass(className, SootClass.BODIES); //添加参数类
        Scene.v().loadNecessaryClasses(); //按照Options中的配置加载必要的类
        logger.info("Basic class loading done.");

        boolean hasClasses = false;
        for (String className : classes) {
            SootClass c = Scene.v().forceResolve(className, SootClass.BODIES); //强制解析参数类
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
//        opt.put("vta","false");
//        opt.put("rta","false");
//        opt.put("field-based","false");
//        opt.put("types-for-sites","false");
//        opt.put("merge-stringbuffer","true");
//        opt.put("string-constants","false");
//        opt.put("simulate-natives","true");
//        opt.put("simplify-offline","false");
//        opt.put("simplify-sccs","false");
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

    static void computeCFG(){
        Collection<SootClass> app = Scene.v().getApplicationClasses();
        for (SootClass sc : app) {
            for (SootMethod method : sc.getMethods()) {
                //生成控制流图
                Body activeBody = method.retrieveActiveBody(); //获取函数体
                BriefUnitGraph cfg = new BriefUnitGraph(activeBody); //创建控制流图
                cfgInfo.addCFG(method, cfg);


//                Set<Local> varSet = getVar(sc, method.getName());
//                printLocalIntersects(varSet);
            }
        }
    }

    private static void constructUnguardedGraph() throws Exception {
        Collection<SootClass> app = Scene.v().getApplicationClasses();
        for (SootClass sc : app) {
            for (SootMethod method : sc.getMethods()) {
                //生成控制流图
                BriefUnitGraph cfg = cfgInfo.getCFG(method);
                if(cfg == null){
                    cfg = new BriefUnitGraph(method.retrieveActiveBody());
                    cfgInfo.addCFG(method, cfg);
                }
                //到达定义分析
                reachDef = new ReachingDefAnalysis(cfg);
                //构造方法method的值流图
                graph.addMethodDependences(method, reachDef);
            }
        }
    }





    private static SootField getField(String classname, String fieldname) {
        Collection app = Scene.v().getApplicationClasses();
        Iterator ci = app.iterator();
        while (ci.hasNext()) {
            SootClass sc = (SootClass)ci.next();
            if (sc.getName().equals(classname))
                return sc.getFieldByName(fieldname);
        }
        throw new RuntimeException("Field "+fieldname+" was not found in class "+classname);
    }

    private static void getVarSet(SootClass sc, String methodname){
        Iterator mi = sc.getMethods().iterator(); //类sc的方法迭代器
        while (mi.hasNext()) {
            SootMethod sm = (SootMethod)mi.next(); //sc的方法sm
            System.err.println(sm.getName());
            if (sm.getName().equals(methodname) && sm.isConcrete()) {
                JimpleBody jb = (JimpleBody)sm.retrieveActiveBody();
                Iterator ui = jb.getUnits().iterator();
                while (ui.hasNext()) {
                    Stmt s = (Stmt)ui.next(); //方法sm内的语句
                    // find definitions
                    Iterator bi = s.getDefBoxes().iterator();
                    while (bi.hasNext()) {
                        Object o = bi.next();
                        if (o instanceof ValueBox) {
                            Value v = ((ValueBox)o).getValue();
                            if (v instanceof Local) {
                                localSet.add((Local) v);
                            }else if(v instanceof StaticFieldRef){
                                staticFieldRefSet.add((StaticFieldRef) v);
                            }else if(v instanceof InstanceFieldRef){
                                instanceFieldRefSet.add((InstanceFieldRef) v);
                            }else if(v instanceof ArrayRef){
                                arrayRefSet.add((ArrayRef) v);
                            }
                        }
                    }
                }
            }
        }
    }

    private static Set<Local> getVar(SootClass sc, String methodname){
        Set<Local> varSet = new HashSet<>();
        Iterator mi = sc.getMethods().iterator(); //类sc的方法迭代器
        while (mi.hasNext()) {
            SootMethod sm = (SootMethod)mi.next(); //sc的方法sm
            System.err.println(sm.getName());
            if (sm.getName().equals(methodname) && sm.isConcrete()) {
                JimpleBody jb = (JimpleBody)sm.retrieveActiveBody();
                Iterator ui = jb.getUnits().iterator();
                while (ui.hasNext()) {
                    Stmt s = (Stmt)ui.next(); //方法sm内的语句
                    // find definitions
                    Iterator bi = s.getDefBoxes().iterator();
                    while (bi.hasNext()) {
                        Object o = bi.next();
                        if (o instanceof ValueBox) {
                            Value v = ((ValueBox)o).getValue();
                            if (v instanceof Local) {
                                varSet.add((Local) v);
                            }
                        }
                    }
                }
            }
        }
        return varSet;
    }

    private static void printPointsToSet(Set ls){
        soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
        Iterator i1 = ls.iterator();
        while (i1.hasNext()) {
            Local l1 = (Local) i1.next(); //变量
            System.out.println(l1.getName() + ":");
            PointsToSet r1 = pta.reachingObjects(l1); //指向集
            if(r1 instanceof EmptyPointsToSet){
                System.out.println("    Empty");
            } else if (r1 instanceof HybridPointsToSet) {
                HybridPointsToSet hybridPointsToSet = (HybridPointsToSet) r1;
                hybridPointsToSet.forall(new P2SetVisitor() {
                    @Override
                    public void visit(Node n) {
                        System.out.println("    " + n);
                    }
                });
            } else {
                System.out.println("    Unknown Type");
            }
        }
        System.out.println();
    }

    private static void printLocalIntersects(Set ls){
        soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
        Iterator i1 = ls.iterator();
        while (i1.hasNext()) {
            Local l1 = (Local) i1.next(); //变量
            PointsToSet r1 = pta.reachingObjects(l1); //指向集
            if (r1 instanceof HybridPointsToSet) {
                Iterator i2 = ls.iterator();
                while (i2.hasNext()) {
                    Local l2 = (Local) i2.next(); //变量
                    PointsToSet r2 = pta.reachingObjects(l2); //指向集
                    if(!l1.equivTo(l2)){
                        System.out.println("["+l1.getName()+","+l2.getName()+"]\t Container intersect? "+((HybridPointsToSet) r1).pointsToSetEquals(r2));
                        if(r2 instanceof HybridPointsToSet)
                            System.out.println("["+l1.getName()+","+l2.getName()+"]\t Container equal? "+(((HybridPointsToSet) r1).pointsToSetHashCode() - ((HybridPointsToSet) r2).pointsToSetHashCode()));
                    }
                }
            }
            System.out.println();
        }
    }

    private static void printPointsToSet(Set ls, SootField f) {
        soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
        Iterator i1 = ls.iterator();
        while (i1.hasNext()) {
            Local l1 = (Local)i1.next();
            //怎么判断l1是否存在域f
            System.out.println(l1.getName() + "." + f.getName() + ":");
            PointsToSet r1 = pta.reachingObjects(l1,f);
            if(r1 instanceof DoublePointsToSet){
                DoublePointsToSet r2 = (DoublePointsToSet)r1;
                if(r2.isEmpty()){
                    System.out.println("    Empty");
                }
                else {
                    r2.getOldSet().forall(new P2SetVisitor() {
                        @Override
                        public void visit(Node n) {
                            System.out.println("    " + n);
                        }
                    });
                    r2.getNewSet().forall(new P2SetVisitor() {
                        @Override
                        public void visit(Node n) {
                            System.out.println("    " + n);
                        }
                    });
                }
            }else if(r1 instanceof EmptyPointsToSet){
                System.out.println("    Empty");
            }else {
                System.out.println("    Unknown Type");
            }
        }
        System.out.println();
    }
}
