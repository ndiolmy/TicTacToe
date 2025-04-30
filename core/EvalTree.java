package core;
/**
 * Write a description of class EvalTree here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class EvalTree
{
    public static long evalTreeCount = 0;
    int eval = Eval.NOT_SET;
    EvalTree[] branch = new EvalTree[9];
    
    public EvalTree() { evalTreeCount++; }
    public synchronized void setMax(int eval) {
        this.eval = Math.max(this.eval, eval);
        notify();
    }
}
