package org.example;

import soot.jimple.infoflow.Infoflow;
import soot.jimple.infoflow.InfoflowConfiguration;
import soot.jimple.infoflow.config.IInfoflowConfig;
import soot.jimple.infoflow.results.DataFlowResult;
import soot.jimple.infoflow.results.InfoflowResults;
import soot.jimple.infoflow.taintWrappers.EasyTaintWrapper;
import soot.options.Options;

import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

public class FlowDroidDemo {
    protected static List<String> sources;
    protected static List<String> sinks;
    protected static String classname = "org.testCase.StringAppend";
    protected static final String source1 = "<org.testCase.SourceSink: java.lang.String source()>";
    protected static final String sink1 = "<org.testCase.SourceSink: void sink(java.lang.String)>";
    protected static final String sink2 = "<org.testCase.SourceSink: void sink(java.lang.String, int)>";
    protected static final String sink3 = "<org.testCase.SourceSink: void sink(java.lang.String, java.lang.String)>";
    protected static final String entry_point = "<"+classname+": void main(java.lang.String[])>";

    protected static String appPath, libPath;

    public static void main(String[] args) throws Exception {
        FlowDroidDemo flowDroidDemo = new FlowDroidDemo();
        flowDroidDemo.run();
    }
    public void run() throws Exception {
        libPath = System.getProperty("java.home") + File.separator + "lib" + File.separator + "rt.jar"; //soot类路径
        System.out.println(libPath);
//        libPath = "";

        appPath = "target/classes"; //应用路径

        sources = new ArrayList<String>();
        sources.add(source1);

        sinks = new ArrayList<String>();
        sinks.add(sink1);
        sinks.add(sink2);
        sinks.add(sink3);

        List<String> epoints = new ArrayList<String>();
        epoints.add(entry_point);

        Infoflow infoFlow = getInfoFlow();
        EasyTaintWrapper easyTaintWrapper = new EasyTaintWrapper(new File("EasyTaintWrapperSource.txt")); //污点包装器


        infoFlow.setTaintWrapper(easyTaintWrapper); //设置污点包装器
        infoFlow.computeInfoflow(appPath, libPath, epoints, sources, sinks); //soot的类路径为libPath，在appPath路径下搜索对入口点epoints，对sources，sinks进行污点分析

        if (infoFlow.isResultAvailable()) {
            InfoflowResults map = infoFlow.getResults();
            if (map.size() > 0) {
                Iterator iterator = map.getResultSet().iterator();
                while(iterator.hasNext()) {
                    DataFlowResult dataFlowResult = (DataFlowResult)iterator.next();
                    System.out.println(dataFlowResult.toString());
                }
            }
        }
    }

//    public static List<String> excludedPackages() {
//        List<String> excludedPackages = new LinkedList<>();
//        excludedPackages.add("sun.*");
//        excludedPackages.add("javax.*");
//        excludedPackages.add("com.sun.*");
//        excludedPackages.add("com.ibm.*");
//        excludedPackages.add("org.xml.*");
//        excludedPackages.add("org.w3c.*");
//        excludedPackages.add("apple.awt.*");
//        excludedPackages.add("com.apple.*");
//        return excludedPackages;
//    }

    private static Infoflow getInfoFlow() {
        Infoflow infoFlow = new Infoflow(); //创建分析纯java程序的Infoflow实例
        infoFlow.setSootConfig(new IInfoflowConfig() {
            @Override
            public void setSootOptions(Options options, InfoflowConfiguration config) { //对soot的选项进行设置
                // TODO: set included packages.
                // options.set_include(includeList);
//                options.set_exclude(excludedPackages());
                options.set_output_format(Options.output_format_none);
            }
        });
        //对flowdroid的选项进行设置
        infoFlow.getConfig().setInspectSinks(false);
        infoFlow.getConfig().setInspectSources(false);
        infoFlow.getConfig().setLogSourcesAndSinks(true);
        return infoFlow;
    }

}
