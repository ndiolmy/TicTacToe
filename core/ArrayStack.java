package core;


/**
 * Write a description of class ArrayStack here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class ArrayStack
{
    private int[][] stack;
    private int stackptr;
    
    /**
     * Constructor for objects of class ArrayStack
     */
    public ArrayStack(int depth)
    {
        stack = new int[depth][9];
        stackptr = 0;
    }

    public int[] allocArray() { return stack[stackptr++]; }
    public void releaseArray() { stackptr--; }
}
