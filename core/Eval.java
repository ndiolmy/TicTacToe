package core;
import java.text.*;
/**
 * Write a description of class Eval here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class Eval
{
    public static final int WIN  = +10000000; 
    public static final int LOSE = -WIN;
    public static final int DRAW = 0;
    public static final int UNDEF = LOSE+1;
    public static final int NOT_SET = -Integer.MAX_VALUE;
    
    private int eval = NOT_SET;
    
    public static final String toString(int eval)
    {
        if (eval==NOT_SET || eval==UNDEF) return "?";
        if (eval>WIN) return "WIN"+(eval-WIN+1);
        if (eval==WIN) return "WIN";
        if (eval<LOSE) return "LOSE"+(LOSE-eval+1);
        if (eval==LOSE) return "LOSE";
        if (eval==DRAW) return "DRAW";
        return Integer.toString(eval);
    }
    
    public static final boolean isKnown(int eval)
    {
        return eval!=NOT_SET && (eval>=WIN || eval<=LOSE || eval==DRAW);
    }
    
    public static final int max(int eval1, int eval2)
    {
        if (eval1==Eval.DRAW && eval2!=Eval.LOSE) return eval2;
        if (eval2==Eval.DRAW && eval1!=Eval.LOSE) return eval1;
        return eval1>eval2 ? eval1 : eval2;
    }

    
    public void set(int eval) { this.eval=eval; }
    public int eval() { return eval; }
}
