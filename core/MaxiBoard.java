package core;
/**
 * Fournit des informations précalculées sur une mini-grille
 * Chacune des 9 cases peut être soit vide, soit occupée par un des 2 joueurs,
 * on construit donc 3^9 mini-grilles.
 * Pour éviter l'ambiguïté du propriétaire d'une grille qui contient deux alignements adverses,
 * dans les grilles remportées on ne s'intéresse qu'à celles qui ne contiennent que la couleur
 * du propriétaire.
 * Dans une grille DRAW on garde les cases de chaque adversaire.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class MaxiBoard
{
    public static final MaxiBoard[] allMaxiBoards = new MaxiBoard[4*4*4*4*4*4*4*4*4];
    private boolean gameOver;
    private int code, winner;
    private final MaxiBoard[][] maxiBoard = new MaxiBoard[4][9]; // les grilles obtenues quand une mini-grille change de statut

    public static final MaxiBoard maxiBoard(int[] tab)
    {
        int code=0;
        for (int i=0, power=1; i<9; i++, power*=4)
            code += tab[i]*power;
        return allMaxiBoards[code];
    }
    public static final MaxiBoard maxiBoard(Board[] miniboards)
    {
        int code=0;
        for (int i=0, power=1; i<9; i++, power*=4)
            code += miniboards[i].owner()*power;
        return allMaxiBoards[code];
    }
    
    public static final MaxiBoard maxiBoard(int code) { return allMaxiBoards[code]; }

    public final boolean isGameOver() { return gameOver; }
    public final boolean isDraw() { return winner==Player.BOTH; }
    public final int code() { return code; }
    public final int winner() { return winner; }
    public final int eval(int player)
    {
        if (gameOver) {
            if (winner==Player.BOTH) return Eval.DRAW;
            return winner==player ? Eval.WIN : Eval.LOSE;
        } else return Eval.NOT_SET;
    }
    public final MaxiBoard resultingMaxiBoard(int position, int player)
    {
        return maxiBoard[player][position];
    }
    
    public void print(int position)
    {
        int convert=this.code;
        for (int i=0; i<position; i++)
            convert/=4;
        switch (convert%4) {
            case Player.X: System.out.print('X'); break;
            case Player.O: System.out.print('O'); break;
            case Player.BOTH: System.out.print('%'); break;
            default: System.out.print('.');
        }
    }
        
    public void printLine(int line)
    {
        switch(line) {
            case 0 : print(Position.NW); print(Position.N); print(Position.NE); break;
            case 1 : print(Position. W); print(Position.C); print(Position. E); break;
            case 2 : print(Position.SW); print(Position.S); print(Position.SE); break;
        }
    }    
    
    public void print()
    {
        printLine(0); System.out.println();
        printLine(1); System.out.println();
        printLine(2); System.out.println();
    }

//************************************************************************************************
// Méthodes pour l'initialisation

    private MaxiBoard(int[] tab) throws IllegalArgumentException
    {
        this.winner = winner(tab);
        this.gameOver = this.winner!=Player.EMPTY;
        this.code = maxiBoardCode(tab);
        // maxiBoard[][] initialisé plus tard
    }
    
    public int winner(int[] tab)
    {
        int[] maxiboard = new int[9];
        for (int i=0; i<9; i++) maxiboard[i]=tab[i];
        // NW-SE diagonal
        int line = maxiboard[0] & maxiboard[4] & maxiboard[8];
        if (line!=0) return line;
        // NE-SW diagonal
        line = maxiboard[2] & maxiboard[4] & maxiboard[6];
        if (line!=0) return line;
        // first column
        line = maxiboard[0] & maxiboard[3] & maxiboard[6];
        if (line!=0) return line;
        // first row
        line = maxiboard[0] & maxiboard[1] & maxiboard[2];
        if (line!=0) return line;
        // second column
        line = maxiboard[1] & maxiboard[4] & maxiboard[7];
        if (line!=0) return line;
        // second row
        line = maxiboard[3] & maxiboard[4] & maxiboard[5];
        if (line!=0) return line;
        // third column
        line = maxiboard[2] & maxiboard[5] & maxiboard[8];
        if (line!=0) return line;
        // third row
        line = maxiboard[6] & maxiboard[7] & maxiboard[8];
        if (line!=0) return line;
        // pas d'alignement possible ?
        for (int i=0; i<9; i++) {
            // une grille vide reste remportable par les deux joueurs
            if (maxiboard[i]==Player.EMPTY) maxiboard[i]=Player.BOTH;
        }
        
        if (   (maxiboard[0] & maxiboard[1] & maxiboard[2]) == 0
            && (maxiboard[3] & maxiboard[4] & maxiboard[5]) == 0
            && (maxiboard[6] & maxiboard[7] & maxiboard[8]) == 0
            && (maxiboard[0] & maxiboard[3] & maxiboard[6]) == 0
            && (maxiboard[1] & maxiboard[4] & maxiboard[7]) == 0
            && (maxiboard[2] & maxiboard[5] & maxiboard[8]) == 0
            && (maxiboard[0] & maxiboard[4] & maxiboard[8]) == 0
            && (maxiboard[2] & maxiboard[4] & maxiboard[6]) == 0)
            return Player.BOTH;
        
        return Player.EMPTY;
    }

    private static final int maxiBoardCode(int[] tab)
    {
        int code=0;
        for (int i=0, power=1; i<9; i++, power*=4)
            code += tab[i]*power;
        return code;
    }
    
    
//***************************************************************************************************
// construit toutes les grilles possibles

    static { //
        int[] tab = new int[9];
        // on crée toutes les grilles même si certaines ne sont pas plausibles
        for (int maxiBoardCode=0; maxiBoardCode<allMaxiBoards.length; maxiBoardCode++) {
            for (int i=0, code=maxiBoardCode; i<9; i++, code>>=2)
                tab[i] = code&3;
            allMaxiBoards[maxiBoardCode] = new MaxiBoard(tab);
        }
        
        // on initialise les liens
        for (int maxiBoardCode = 0; maxiBoardCode<allMaxiBoards.length; maxiBoardCode++) {
            MaxiBoard maxiBoard = allMaxiBoards[maxiBoardCode];
            for (int i=0, code=maxiBoardCode; i<9; i++, code>>=2)
                tab[i] = code&3;
            
            for (int position=0, power=1; position<9; position++, power<<=2) {
                int code = maxiBoardCode & ~(power*3);
                for (int i=0; i<4; i++)
                    maxiBoard.maxiBoard[i][position] = allMaxiBoards[code+power*i];
            }
        }
    }
    
}
