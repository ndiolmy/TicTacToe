package core;
/**
 * Write a description of class Position here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class Position
{
    public static final int NW=0, N=1, NE=2, W=3, C=4, E=5, SW=6, S=7, SE=8;
    
    public static final String toString(int pos)
    {
        switch (pos) {
            case NW: return "NW";
            case N: return "N";
            case NE: return "NE";
            case  W: return "W";
            case  C: return "C";
            case  E: return "E";
            case SW: return "SW";
            case S : return "S";
            case SE: return "SE";
            default: return "error";
        }
    }
    
    public static final int readPosition(String string) throws IllegalArgumentException
    {
        try { 
            return Integer.parseInt(string); 
        }
        catch (Exception e) { 
            final String[] names = { "NW","N","NE","W","C","E","SW","S","SE" };
            for (int i=0; i<9; i++)
                if (string.equals(names[i])) return i;
            throw new IllegalArgumentException();
        }
    }
}
