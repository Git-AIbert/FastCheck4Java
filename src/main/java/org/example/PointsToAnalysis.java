package org.example;

import java.util.*;

import soot.EntryPoints;
import soot.Local;
import soot.PointsToSet;
import soot.Scene;
import soot.SootClass;
import soot.SootField;
import soot.SootMethod;
import soot.Value;
import soot.ValueBox;
import soot.jimple.ClassConstant;
import soot.jimple.JimpleBody;
import soot.jimple.Stmt;
//import soot.jimple.paddle.PaddleTransformer;
import soot.jimple.spark.SparkTransformer;
import soot.jimple.spark.pag.Node;
import soot.jimple.spark.sets.DoublePointsToSet;
import soot.jimple.spark.sets.P2SetVisitor;
import soot.tagkit.*;

public class PointsToAnalysis {
	
	// Make sure we get line numbers and whole program analysis
	static {
		soot.options.Options.v().set_keep_line_number(true);
		soot.options.Options.v().set_whole_program(true);
		soot.options.Options.v().setPhaseOption("cg","verbose:true");
		soot.options.Options.v().set_soot_classpath(
				"src/main/java" +
//				"target/classes" +
				":/Library/Java/JavaVirtualMachines/jdk1.8.0_281.jdk/Contents/Home/jre/lib/rt.jar" +
				":/Library/Java/JavaVirtualMachines/jdk1.8.0_281.jdk/Contents/Home/jre/lib/jce.jar");
	}
	
	private static SootClass loadClass(String name, boolean main) {
		SootClass c = Scene.v().loadClassAndSupport(name);
		c.setApplicationClass();
		if (main) Scene.v().setMainClass(c);
		return c;
	}
	
	public static void main(String[] args) {
//		loadClass("org.testCase.Item",false);
		loadClass("org.testCase.Container",false);
		SootClass c = loadClass(args[1],true);

		Scene.v().loadNecessaryClasses(); //加载必需的类
		Scene.v().setEntryPoints(EntryPoints.v().all()); //设置入口点
		
//		if (args[0].equals("paddle"))
//			setPaddlePointsToAnalysis();
//		else if (args[0].equals("spark"))
			setSparkPointsToAnalysis();

//		SootField f = getField("org.testCase.Container","item");
//		Map/*<Local>*/ ls = getLocals(c,args[2],"org.testCase.Container");
		Set lSet = getLocalSet(c,args[2],"org.testCase.Container");




		printPointsToSet(lSet);
		printLocalSetIntersects(lSet);
//		printLocalIntersects(ls);
//		printFieldIntersects(ls,f);
	}

	static void setSparkPointsToAnalysis() {
		System.out.println("[spark] Starting analysis ...");
				
		HashMap opt = new HashMap();
		opt.put("enabled","true");
		opt.put("verbose","true");
		opt.put("ignore-types","false");          
		opt.put("force-gc","false");            
		opt.put("pre-jimplify","false");          
		opt.put("vta","false");                   
		opt.put("rta","false");                   
		opt.put("field-based","false");           
		opt.put("types-for-sites","false");        
		opt.put("merge-stringbuffer","true");   
		opt.put("string-constants","false");     
		opt.put("simulate-natives","true");      
		opt.put("simple-edges-bidirectional","false"); //TODO:false
		opt.put("on-fly-cg","true");     //TODO:true
		opt.put("simplify-offline","false");    
		opt.put("simplify-sccs","false");        
		opt.put("ignore-types-for-sccs","false");
		opt.put("propagator","worklist");
		opt.put("set-impl","double");
		opt.put("double-set-old","hybrid");         
		opt.put("double-set-new","hybrid");
		opt.put("dump-html","false");
		opt.put("dump-pag","false"); //TODO:false
		opt.put("dump-solution","false");        
		opt.put("topo-sort","false");           
		opt.put("dump-types","true");             
		opt.put("class-method-var","true");     
		opt.put("dump-answer","false");  //TODO:false
		opt.put("add-tags","false");             
		opt.put("set-mass","false"); 		
		
		SparkTransformer.v().transform("",opt);
		
		System.out.println("[spark] Done!");
	}

//	private static void setPaddlePointsToAnalysis() {
//		System.out.println("[paddle] Starting analysis ...");
//
//		System.err.println("Soot version string: "+soot.Main.v().versionString);
//
//		HashMap opt = new HashMap();
//		opt.put("enabled","true");
//		opt.put("verbose","true");
//		opt.put("bdd","true");
//		opt.put("backend","buddy");
//		opt.put("context","kcfa");
//		opt.put("k","2");
//		//		opt.put("context-heap","true");
//		opt.put("propagator","auto");
//		opt.put("conf","ofcg");
//		opt.put("order","32");
//		opt.put("q","auto");
//		opt.put("set-impl","double");
//		opt.put("double-set-old","hybrid");
//		opt.put("double-set-new","hybrid");
//		opt.put("pre-jimplify","false");
//
//
//		PaddleTransformer pt = new PaddleTransformer();
//		PaddleOptions paddle_opt = new PaddleOptions(opt);
//		pt.setup(paddle_opt);
//		pt.solve(paddle_opt);
//		soot.jimple.paddle.Results.v().makeStandardSootResults();
//
//		System.out.println("[paddle] Done!");
//	}
	
	private static int getLineNumber(Stmt s) {
		Iterator ti = s.getTags().iterator();
		while (ti.hasNext()) {
			Object o = ti.next();
			if (o instanceof LineNumberTag) 
				return Integer.parseInt(o.toString());
			if (o instanceof SourceLnNamePosTag)
				return ((SourceLnNamePosTag) o).startLn();
		}
		return -1;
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
	private static Map/*<Integer,Local>*/ getLocals(SootClass sc, String methodname, String typename) {
		Map res = new HashMap();
		Iterator mi = sc.getMethods().iterator();
		while (mi.hasNext()) {
			SootMethod sm = (SootMethod)mi.next();
			System.err.println(sm.getName());
			if (true && sm.getName().equals(methodname) && sm.isConcrete()) {
				JimpleBody jb = (JimpleBody)sm.retrieveActiveBody();
				Iterator ui = jb.getUnits().iterator();
				while (ui.hasNext()) {
					Stmt s = (Stmt)ui.next();						
					int line = getLineNumber(s);
					// find definitions
					Iterator bi = s.getDefBoxes().iterator();
					while (bi.hasNext()) {
						Object o = bi.next();
						if (o instanceof ValueBox) {
							Value v = ((ValueBox)o).getValue();
							if (v.getType().toString().equals(typename) && v instanceof Local)
								res.put(new Integer(line),v);
						}
					}					
				}
			}
		}
		
		return res;
	}
	private static Set getLocalSet(SootClass sc, String methodname, String typename){
		Set res = new HashSet();
		Iterator mi = sc.getMethods().iterator(); //类sc的方法迭代器
		while (mi.hasNext()) {
			SootMethod sm = (SootMethod)mi.next(); //sc的方法sm
			System.err.println(sm.getName());
			if (true && sm.getName().equals(methodname) && sm.isConcrete()) {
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
							if (v.getType().toString().equals(typename) && v instanceof Local)
								res.add(v);
						}
					}
				}
			}
		}

		return res;
	}
	
	private static void printLocalIntersects(Map/*<Integer,Local>*/ ls) {
		soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
		Iterator i1 = ls.entrySet().iterator();
		while (i1.hasNext()) {
			Map.Entry e1 = (Map.Entry)i1.next();
			int p1 = ((Integer)e1.getKey()).intValue();
			Local l1 = (Local)e1.getValue();
			PointsToSet r1 = pta.reachingObjects(l1);
			Iterator i2 = ls.entrySet().iterator();
			while (i2.hasNext()) {
				Map.Entry e2 = (Map.Entry)i2.next();
				int p2 = ((Integer)e2.getKey()).intValue();
				Local l2 = (Local)e2.getValue();
				PointsToSet r2 = pta.reachingObjects(l2);	
				if (p1<p2) //TODO: p1<=p2
//					System.out.println("["+p1+","+p2+"]\t Container intersect? "+r1.hasNonEmptyIntersection(r2));
					System.out.println("["+l1.getName()+","+l2.getName()+"]\t Container intersect? "+r1.hasNonEmptyIntersection(r2));
			}
		}
	}

	private static void printLocalSetIntersects(Set ls) {
		soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
		Iterator i1 = ls.iterator();
		while (i1.hasNext()) {
			Local l1 = (Local)i1.next();
			PointsToSet r1 = pta.reachingObjects(l1);
			Iterator i2 = ls.iterator();
			while (i2.hasNext()) {
				Local l2 = (Local)i2.next();
				PointsToSet r2 = pta.reachingObjects(l2);
				if(l1.equivHashCode() < l2.equivHashCode())
					System.out.println("["+l1.getName()+","+l2.getName()+"]\t Container intersect? "+r1.hasNonEmptyIntersection(r2));
			}
		}
	}

	private static void printFieldIntersects(Map/*<Integer,Local>*/ ls, SootField f) {
		soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
		Iterator i1 = ls.entrySet().iterator();
		while (i1.hasNext()) {
			Map.Entry e1 = (Map.Entry)i1.next();
			int p1 = ((Integer)e1.getKey()).intValue();
			Local l1 = (Local)e1.getValue();
			PointsToSet r1 = pta.reachingObjects(l1,f);
			Iterator i2 = ls.entrySet().iterator();
			while (i2.hasNext()) {
				Map.Entry e2 = (Map.Entry)i2.next();
				int p2 = ((Integer)e2.getKey()).intValue();
				Local l2 = (Local)e2.getValue();
				PointsToSet r2 = pta.reachingObjects(l2,f);	
				if (p1<=p2)
					System.out.println("["+p1+","+p2+"]\t Container.item intersect? "+r1.hasNonEmptyIntersection(r2));
			}
		}
	}
	private static void printPointsToSet(Set ls){
		soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
		Iterator i1 = ls.iterator();
		while (i1.hasNext()) {
			Local l1 = (Local) i1.next(); //变量
			PointsToSet r1 = pta.reachingObjects(l1); //指向集
			assert r1 instanceof DoublePointsToSet;
			DoublePointsToSet r2 = (DoublePointsToSet)r1;
			System.out.println(l1.getName() + ":");
			r2.getOldSet().forall(new P2SetVisitor() {
				@Override
				public void visit(Node n) {
					System.out.println("    " + n);
				}
			});
		}
		System.out.println();
	}
}
