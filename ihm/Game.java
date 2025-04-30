package ihm;
import core.*;
import java.io.*;
/**
 * Write a description of class Damier here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class Game
{
    private IHM ihm;
    
    public Game(int me, String title) throws IOException
    {
        this.ihm = new IHM(title, me, new TicTactics());
    }

    public void run() 
    { 
        ihm.initGame();
        ihm.firstMove();
        ihm.game(); 
    }
        
    public static void main(String[] args) throws IOException
    {
        if (args.length!=2) {
            System.out.println("java Game o|x opponent_name");
            System.exit(1);
        }
        int me = Character.toLowerCase(args[0].charAt(0))=='o' ? Player.O : Player.X;
        new Game(me,args[1]).run();
    }
   

}
