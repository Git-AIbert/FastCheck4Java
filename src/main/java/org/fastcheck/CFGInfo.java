package org.fastcheck;

import org.fastcheck.util.ThreeLevelMap;
import org.fastcheck.util.TwoLevelMap;
import soot.SootMethod;
import soot.Unit;
import soot.Value;
import soot.jimple.IdentityStmt;
import soot.jimple.ReturnStmt;
import soot.jimple.Stmt;
import soot.toolkits.graph.BriefUnitGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class CFGInfo {
    Map<SootMethod, BriefUnitGraph> cfgs = new HashMap<>();
    TwoLevelMap<SootMethod, Value, IdentityStmt> identityStmts = new TwoLevelMap<>();
    Map<SootMethod, ArrayList<ReturnStmt>> method2Rets = new HashMap<>();
    Map<SootMethod, ArrayList<IdentityStmt>> method2Ids = new HashMap<>();

    public void addCFG(SootMethod method, BriefUnitGraph graph){
        cfgs.put(method, graph);
        for (Unit unit : graph.getBody().getUnits()) {
            if(unit instanceof IdentityStmt){
                IdentityStmt identityStmt = (IdentityStmt)unit;
                addIdentityStmt(method, identityStmt);
            }
            if(unit instanceof ReturnStmt){
                ReturnStmt returnStmt = (ReturnStmt)unit;
                addReturnStmt(method, returnStmt);
            }
        }
    }

    public BriefUnitGraph getCFG(SootMethod method){
        return cfgs.get(method);
    }

    public void addReturnStmt(SootMethod method, ReturnStmt returnStmt){
        ArrayList<ReturnStmt> rets = method2Rets.get(method);
        if(rets == null){
            rets = new ArrayList<>();
            method2Rets.put(method, rets);
        }
        rets.add(returnStmt);
    }

    public ArrayList<ReturnStmt> getReturnStmts(SootMethod method){
        return method2Rets.get(method);
    }

    public ArrayList<ReturnStmt> getReturnStmt(SootMethod method){
        return method2Rets.get(method);
    }

    public void addIdentityStmt(SootMethod method, IdentityStmt identityStmt){
        identityStmts.put(method, identityStmt.getLeftOp(), identityStmt);

        ArrayList<IdentityStmt> ids = method2Ids.get(method);
        if(ids == null){
            ids = new ArrayList<>();
            method2Ids.put(method, ids);
        }
        ids.add(identityStmt);
    }

    public ArrayList<IdentityStmt> getIdentityStmts(SootMethod method){
        return method2Ids.get(method);
    }

    public IdentityStmt getIdentityStmt(SootMethod method, Value value){
        return identityStmts.get(method, value);
    }
}
