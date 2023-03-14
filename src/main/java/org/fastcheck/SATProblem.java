package org.fastcheck;

import org.fastcheck.bool.BoolExpr;
import org.fastcheck.bool.Not;
import org.sat4j.core.*;
import org.sat4j.minisat.*;
import org.sat4j.specs.*;

import java.util.*;
import java.lang.Math;

class SATProblem {

    // ISolver instance, created by isSatisfiable()
    private ISolver solver = null;
    // List of variables, ordered by id, created by isSatisfiable()
    // (note: variable ids start at 1, so indexes into variables must subtract 1)
    private List<BoolExpr> variables = null;

    // null indicates that isSatisfiable has not been called
    private Boolean satisfiable = null;

    private HashSet<HashSet<BoolExpr>> clauses = new HashSet<HashSet<BoolExpr>>(); //所有子句

    public static List<BoolExpr> solve(BoolExpr e) {
        // Do the CNF conversion
        List<List<BoolExpr>> flatcnf = new LinkedList<List<BoolExpr>>();
        BoolExpr cnf = e.toCNF(); //转换为CNF
        cnf.flatCNF(flatcnf); //拍平CNF，保存到flatcnf
        SATProblem p = new SATProblem();
        List<BoolExpr> solution = solve(p, flatcnf); //用p求解flatcnf，返回满足SAT问题的BoolExpr列表
        return solution;
    }

    /** returns a list of BoolExpr that satisfies the cnf formula
     or null if it is not satisfiable */
    public static List<BoolExpr> solve(SATProblem p, List<List<BoolExpr>> cnf)  {
        for(List<BoolExpr> clause : cnf) {
            p.addClause(clause); //p添加子句
        }
        try {
            return p.model(); //返回求解结果
        } catch (TimeoutException e) { //超时异常
            System.err.println("model() threw a TimeoutException, SAT solver returning null: " + e);
            return null;
        } catch (ContradictionException e) { //矛盾异常
            System.err.println("model() threw a Contradiction Exception, SAT solver returning null: " + e);
            return null;
        }
    }

    /** returns a list of BoolExpr that satisfies the SAT problem
     or null if it is not satisfiable */
    public List<BoolExpr> model() throws TimeoutException, ContradictionException { //将问题转换为sat4j可以解决的形式，使用sat4j求解
        if (satisfiable ==  null)
            this.isSatisfiable(); //计算可满足性

        if (!satisfiable.booleanValue()) //如果该问题没有解
            return null;

        int[] m = solver.model(); //使用solver求解结果
        ArrayList<BoolExpr> l = new ArrayList<BoolExpr>();
        for(int i = 0; i < m.length; i++) {
            BoolExpr e = variables.get(Math.abs(m[i])-1); //通过编号找到对应的base
            if(m[i] < 0)
                e = e.not(); //对base取非
            l.add(e); //将布尔表达式放入l
        }
        return l;
    }

    // Add a clause to the SAT problem
    public void addClause(Iterable<BoolExpr> guards) {
        HashSet<BoolExpr> clause = new HashSet<BoolExpr>();
        for(BoolExpr g : guards) {
            clause.add(g);
        }
        clauses.add(clause); //将条件加入子句
    }

    // Is the SAT problem satisfiable?
    public boolean isSatisfiable() throws ContradictionException, TimeoutException {
        // assign an integer to each guard
        Map<BoolExpr,Integer> id = new HashMap<BoolExpr,Integer>();
        variables = new ArrayList<BoolExpr>();
        for(Set<BoolExpr> clause : clauses) { //收集子句中的变量放入variables，用于保存solver的子句和布尔表达式的关系
            for(BoolExpr g : clause) {
                BoolExpr base = baseGuard(g);
                if(!id.containsKey(base)) {
                    id.put(base, new Integer(id.size()+1)); //id是base在solver中的子句
                    variables.add(base); //将base放入variables
                }
            }
        }
        //使用sat4j进行求解
        solver = SolverFactory.newDefault(); //通过sat4j的求解器工厂获取默认求解器solver

        // tell the solver what to expect
        solver.newVar(id.size()); //求解器创建变量
        solver.setExpectedNumberOfClauses(clauses.size()); //设置子句数

        // convert each clause into an instance of sat4j's VecInt structure
        for(Set<BoolExpr> clause : clauses) { //将每个子句转换为 sat4j 的 VecInt 结构的实例
            VecInt vclause = new VecInt();
            for(BoolExpr g : clause) {
                int gid = id.get(baseGuard(g));
                vclause.push((negate(g) ? -gid : gid)); //如果子句是not，对其id取相反数后放入vclause
            }
            solver.addClause(vclause); //solver添加子句
        }

        boolean s = solver.isSatisfiable(); //使用solver判断可满足性
        satisfiable = new Boolean(s);
        return s;
    }

    // ---- For handling "Not" guards
    private BoolExpr baseGuard(BoolExpr g) {
        if(g instanceof Not) {
            return baseGuard(((Not)g).base);
        } else
            return g;
    }

    private boolean negate(BoolExpr g) {
        return (g instanceof Not);
    }

}
