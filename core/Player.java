package core;
import java.io.BufferedReader;
import java.io.IOException;
/**
 * Write a description of class Player here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class Player
{
   public static final int EMPTY=0, X=1, O=2, BOTH=X|O;
   private int player;
   
   public Player(int player) { this.player=player; }
   
   public static int player(String[] lines, int line, int col)
   {
       switch (lines[line].charAt(col)) {
            case 'O': case 'o': return O;
            case 'X': case 'x': return X;
            case '.': case ' ': return EMPTY;
            default : return BOTH;
       }
   }
   
   public static int readTurn(String playerString)
   {
       switch (playerString.charAt(0)) {
           case 'o': case 'O': return Player.O;
           case 'x': case 'X': return Player.X;
           default:
                System.out.println("Error reading turn");
                System.exit(1);
                return 0;
       }
   }
    
   public static int readTurn(BufferedReader in) throws IOException
   {
       return readTurn(in.readLine());
   }
   
   public static String toString(int player) 
   {
       switch (player) {
           case EMPTY: return " ";
           case X: return "X";
           case O: return "O";
           default: return "%";
        }
   }
   
   public String toString() { return toString(player); }
   
   public static int other(int player) { return BOTH^player; }
}
