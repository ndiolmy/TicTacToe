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
public class Board
{
    public static final Board[] allBoards = new Board[3*3*3*3*3*3*3*3*3];
    private int[] tab = new int[9];
    private boolean owned, isFull;
    private int code, owner, nbEmpty;
    private final Board[] boardX = new Board[9]; // les grilles obtenues en jouant X dans une case
    private final Board[] boardO = new Board[9]; // les grilles obtenues en jouant O dans une case
    private double probaWinX, probaWinO, probaDraw;  // non initialisé par défaut
    private double probaWinXifXplay, probaWinXifOplay, probaWinOifXplay,probaWinOifOplay;
    private double probaWinOafterXplay, probaWinXafterOplay;
    private int bestX, bestO;
    // et la même chose en interdisant une case (si ce n'est pas la dernière)
    private double[] probaWinOcomingFrom = new double[9]; // l'indice indique depuis quelle grille on vient
    private double[] probaWinXcomingFrom = new double[9]; // l'indice indique depuis quelle grille on vient

    public static final Board board(int[] tab)
    {
        int code=0;
        for (int i=0, power=1; i<9; i++, power*=3)
            code += tab[i]*power;
        return allBoards[code];
    }
    
    public static final Board board(int code) { return allBoards[code]; }

    public final int player(int position) { return tab[position]; }
    public final boolean isEmpty(int position) { return tab[position]==Player.EMPTY; }
    public final boolean isOwned() { return owned; }
    public final boolean isFull() { return isFull; }
    public final boolean isDraw() { return owner==Player.BOTH; }
    public final int code() { return code; }
    public final int owner() { return owner; }
    public final int remaining() { return nbEmpty; }
    public final int getBestX() { return bestX; }
    public final int getBestO() { return bestO; }
    public final int getBest(int player) { return player==Player.X ? bestX : bestO ; }
    public final double getProbaWinX() { return probaWinX; }
    public final double getProbaWinO() { return probaWinO; }
    public final double getProbaWinXifXplay() { return probaWinXifXplay; }
    public final double getProbaWinOifXplay() { return probaWinOifXplay; }
    public final double getProbaWinXifOplay() { return probaWinXifOplay; }
    public final double getProbaWinOifOplay() { return probaWinOifOplay; }
    public final double getProbaWin(int player) { return player==Player.X ? probaWinX : probaWinO; }
    /** 
     * Probabilité que le joueur spécifié gagne cette grille après que l'adversaire y joue dedans
     *  (l'adverse y jouant aléatoirement dedans, avec la contrainte de ne pas retourner dans la grille précédente)
     */
    public final double getProbaWinIfPlay(int player) { return player==Player.X ? probaWinXifXplay : probaWinOifOplay; }
    public final double getProbaWinIfAdvPlay(int player) { return player==Player.X ? probaWinXifOplay : probaWinOifXplay; }
    public final double getProbaWinComingFrom(int lastBoardNum,int player) {
        if (lastBoardNum==-1)
            return player==Player.X ? probaWinXafterOplay : probaWinOafterXplay;
        else
            return player==Player.X ? probaWinXcomingFrom[lastBoardNum] : probaWinOcomingFrom[lastBoardNum];
    }
    public final Board resultingBoard(int position, int player)
    {
        return player==Player.X ? boardX[position] : boardO[position];
        /*
        Board resultingBoard = player==Player.X ? boardX[position] : boardO[position];
        if (resultingBoard!=null) return resultingBoard;
        return null;
        */
    }
    public final Board remove(int position)
    {
        int[] tab = new int[9];
        for (int i=0; i<9; i++) tab[i]=this.tab[i];
        tab[position]=Player.EMPTY;
        return board(tab);
    }
    
    public void print(int position)
    {
        int convert=this.code;
        for (int i=0; i<position; i++)
            convert/=3;
        switch (convert%3) {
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

    private Board(int[] tab) throws IllegalArgumentException
    {
        for (int i=0; i<9; i++) this.tab[i]=tab[i];
        if (hasRow(tab,Player.X)) { this.owned=true; this.owner=Player.X; }
        if (hasRow(tab,Player.O)) { this.owned=true; this.owner=Player.O; }
        if (!isWinable(tab))      { this.owned=true; this.owner=Player.BOTH; }
        
        switch (this.owner) {
            case Player.X : 
                this.probaWinX = this.probaWinXifXplay = this.probaWinXifOplay = 1.0;
                this.probaWinO = this.probaWinOifOplay = this.probaWinOifXplay = 0.0; 
                this.probaDraw = 0.0; 
                break;
            case Player.O : 
                this.probaWinO = this.probaWinOifOplay = this.probaWinOifXplay = 1.0; 
                this.probaWinX = this.probaWinXifXplay = this.probaWinXifOplay = 0.0; 
                this.probaDraw = 0.0; 
                break;
            case Player.BOTH : 
                this.probaWinX = this.probaWinXifXplay = this.probaWinXifOplay = 1.0;
                this.probaWinO = this.probaWinOifOplay = this.probaWinOifXplay = 1.0; 
                this.probaDraw = 1.0; 
                break;
            default : this.probaWinX = this.probaWinO = this.probaDraw = -1.0; break; // calculés plus tard
        }

        this.code = boardCode(tab);
        this.nbEmpty=0;
        for (int i=0; i<9; i++)
            if (tab[i]==Player.EMPTY)
                nbEmpty++;
        this.isFull = this.nbEmpty==0;
    }

    private void init() throws NoSuchFieldError
    {
        int[] tab = new int[9];
        for (int i=0, code=this.code; i<9; i++, code/=3)
            tab[i] = code%3;
            
        for (int i=0, power=1; i<9; i++, power*=3) {
            if (tab[i]!=Player.EMPTY) {
                boardX[i]=boardO[i]=null;
            } else if (owner==Player.X || owner==Player.O) {
                boardX[i]=boardO[i]=allBoards[this.code+owner*power];
            } else {
                if (!makesRow(tab,i,Player.X)) boardX[i]=allBoards[this.code+Player.X*power];
                else boardX[i]=allBoards[canonicalCode(tab,Player.X)+Player.X*power];
            
                if (!makesRow(tab,i,Player.O)) boardO[i]=allBoards[this.code+Player.O*power];
                else boardO[i]=allBoards[canonicalCode(tab,Player.O)+Player.O*power];
            }
        }
    // il faut initialiser les probabilités des grilles dans l'ordre
    // (les grilles les plus remplies d'abord) sinon on lève une erreur
        if (this.probaWinX!=-1) return; // déjà initialisée
        
        double probaXifXplay=0, probaXifOplay=0, probaOifXplay=0, probaOifOplay=0, probaDraw=0;
        double probaXafterXplay=0, probaXafterOplay=0, probaOafterXplay=0, probaOafterOplay=0;
        bestX=-1;
        bestO=-1;
        double bestScoreX=-2, bestScoreO=-2;
        for (int i=0; i<9; i++) {
            if (tab[i]!=Player.EMPTY) continue;
            if (boardX[i].probaWinX < 0 || boardO[i].probaWinX < 0)
                throw new NoSuchFieldError();
                
            if (boardX[i].probaWinX-boardX[i].probaWinO > bestScoreX) { 
                bestX=i; 
                bestScoreX=boardX[i].probaWinX-boardX[i].probaWinO; 
            }
            if (boardO[i].probaWinO-boardO[i].probaWinX > bestScoreO) { 
                bestO=i; 
                bestScoreO=boardO[i].probaWinO-boardO[i].probaWinX; 
            }
            
            probaXafterXplay += boardX[i].probaWinX;
            probaXafterOplay += boardO[i].probaWinX;
            probaOafterXplay += boardX[i].probaWinO;
            probaOafterOplay += boardO[i].probaWinO;
        }

        if (nbEmpty==1) {
            probaXifXplay = boardX[bestX].probaWinX;
            probaXifOplay = boardO[bestO].probaWinX;
            probaOifOplay = boardO[bestO].probaWinO;
            probaOifXplay = boardX[bestX].probaWinO;
            probaDraw = (boardX[bestX].probaDraw + boardO[bestO].probaDraw) / 2;
        }
        else 
        for (int i=0; i<9; i++) {
            if (tab[i]!=Player.EMPTY) continue;
            
            // une chance sur deux que ce soit X ou O qui joue dans la mini-grille en premier...
            // On suppose une distribution des coups pour chaque joueur de 3/4 pour le coup qui donne la 
            // meilleure probabilité de gain, et le dernier quart réparti sur les autres coups
            if (i==bestX) {
                probaXifXplay += boardX[i].probaWinX * 3/4;
                probaOifXplay += boardX[i].probaWinO * 3/4;
                probaDraw += boardX[i].probaDraw * 3/4 /2;
            } else {
                probaXifXplay += boardX[i].probaWinX / 4 / (nbEmpty-1);
                probaOifXplay += boardX[i].probaWinO / 4 / (nbEmpty-1);
                probaDraw += boardX[i].probaDraw / 4 / (nbEmpty-1) / 2;
            }
            
            if (i==bestO) {
                probaOifOplay += boardO[i].probaWinO * 3/4;
                probaXifOplay += boardO[i].probaWinX * 3/4;
                probaDraw += boardO[i].probaDraw * 3/4 /2;
            } else {
                probaOifOplay += boardO[i].probaWinO / 4 / (nbEmpty-1);
                probaXifOplay += boardO[i].probaWinX / 4 / (nbEmpty-1);
                probaDraw += boardO[i].probaDraw / 4 / (nbEmpty-1) / 2;
            }
        }
        this.probaWinXifXplay = probaXifXplay;
        this.probaWinXifOplay = probaXifOplay;
        this.probaWinX = (this.probaWinXifXplay + this.probaWinXifOplay) / 2;
        this.probaWinOifXplay = probaOifXplay;
        this.probaWinOifOplay = probaOifOplay;
        this.probaWinO = (this.probaWinOifXplay + this.probaWinOifOplay) / 2;
        this.probaDraw = probaDraw;
        
        // et on divise par le nombre de cases jouables
        if (nbEmpty==0) throw new NoSuchFieldError();
        for (int i=0; i<9; i++) {
            if (tab[i]!=Player.EMPTY) continue;
            if (nbEmpty==1) probaWinXcomingFrom[i] = probaXafterOplay;
            else probaWinXcomingFrom[i] = (probaXafterOplay - boardO[i].probaWinX) / (nbEmpty-1);
        }
        this.probaWinXafterOplay = probaXafterOplay / nbEmpty;
        this.probaWinOafterXplay = probaOafterXplay / nbEmpty;
    }

    private static final int boardCode(int[] tab)
    {
        int code=0;
        for (int i=0, power=1; i<9; i++, power*=3)
            code += tab[i]*power;
        return code;
    }
    
    private static final int canonicalCode(int[] tab, int player)
    {
        int code=0;
        for (int i=0, power=1; i<9; i++, power*=3)
            if (tab[i]!=Player.EMPTY) code += player*power;
        return code;
    }
    
    private static final boolean hasRow(int[] tab, int player)
    {
        return (tab[Position.NW] & tab[Position.N ] & tab[Position.NE])==player
            || (tab[Position. W] & tab[Position.C ] & tab[Position. E])==player
            || (tab[Position.SW] & tab[Position.S ] & tab[Position.SE])==player
            || (tab[Position.NW] & tab[Position. W] & tab[Position.SW])==player
            || (tab[Position.N ] & tab[Position.C ] & tab[Position.S ])==player
            || (tab[Position.NE] & tab[Position. E] & tab[Position.SE])==player
            || (tab[Position.NW] & tab[Position.C ] & tab[Position.SE])==player
            || (tab[Position.SW] & tab[Position.C ] & tab[Position.NE])==player;
    }
    
    private static final boolean contains(int[] tab, int player)
    {
        return tab[Position.NW]==player || tab[Position.N]==player || tab[Position.NE]==player
            || tab[Position. W]==player || tab[Position.C]==player || tab[Position. E]==player
            || tab[Position.SW]==player || tab[Position.S]==player || tab[Position.SE]==player;
    }
    
    private static final boolean makesRow(int[] tab, int position, int player)
    {
        switch (position) {
            case Position.C :
                return (tab[Position. E] & tab[Position.W]  & player) != 0
                   ||  (tab[Position.N ] & tab[Position.S]  & player) != 0
                   ||  (tab[Position.NE] & tab[Position.SW] & player) != 0
                   ||  (tab[Position.NW] & tab[Position.SE] & player) != 0;
            case Position.N : 
                return (tab[Position.NE] & tab[Position.NW] & player) != 0
                   ||  (tab[Position.C ] & tab[Position.S]  & player) != 0;
            case Position.E : 
                return (tab[Position.NE] & tab[Position.SE] & player) != 0
                   ||  (tab[Position.C ] & tab[Position.W]  & player) != 0;
            case Position.S : 
                return (tab[Position.SE] & tab[Position.SW] & player) != 0
                   ||  (tab[Position.C ] & tab[Position.N]  & player) != 0;
            case Position.W : 
                return (tab[Position.NW] & tab[Position.SW] & player) != 0
                   ||  (tab[Position.C ] & tab[Position.E]  & player) != 0;
            case Position.NE : 
                return (tab[Position.N]  & tab[Position.NW] & player) != 0
                   ||  (tab[Position.C]  & tab[Position.SW] & player) != 0
                   ||  (tab[Position.E]  & tab[Position.SE] & player) != 0;
            case Position.SE : 
                return (tab[Position.S]  & tab[Position.SW] & player) != 0
                   ||  (tab[Position.C]  & tab[Position.NW] & player) != 0
                   ||  (tab[Position.E]  & tab[Position.NE] & player) != 0;
            case Position.SW : 
                return (tab[Position.S]  & tab[Position.SE] & player) != 0
                   ||  (tab[Position.C]  & tab[Position.NE] & player) != 0
                   ||  (tab[Position.W]  & tab[Position.NW] & player) != 0;
            case Position.NW : 
                return (tab[Position.N]  & tab[Position.NE] & player) != 0
                   ||  (tab[Position.C]  & tab[Position.SE] & player) != 0
                   ||  (tab[Position.W]  & tab[Position.SW] & player) != 0;
            default : return tab[position]==0; // forces arrayIndexOutOfBandException
        }
    }

    private static final boolean isWinable(int[] tab)
    {
        return  (tab[Position.NW]|tab[Position.N]|tab[Position.NE])!=Player.BOTH
             || (tab[Position. W]|tab[Position.C]|tab[Position. E])!=Player.BOTH
             || (tab[Position.SW]|tab[Position.S]|tab[Position.SE])!=Player.BOTH
             || (tab[Position.NW]|tab[Position.W]|tab[Position.SW])!=Player.BOTH
             || (tab[Position.N ]|tab[Position.C]|tab[Position.S ])!=Player.BOTH
             || (tab[Position.NE]|tab[Position.E]|tab[Position.SE])!=Player.BOTH
             || (tab[Position.NW]|tab[Position.C]|tab[Position.SE])!=Player.BOTH
             || (tab[Position.NE]|tab[Position.C]|tab[Position.SW])!=Player.BOTH;
    }
    
//***************************************************************************************************
// construit toutes les grilles possibles

    static { //
        int[] tab = new int[9];
        // on ne crée que les grilles canoniques
        for (int boardCode=0; boardCode<allBoards.length; boardCode++) {
            for (int i=0, code=boardCode; i<9; i++, code/=3)
                tab[i] = code%3;
            if (hasRow(tab,Player.X) && contains(tab,Player.O) || hasRow(tab,Player.O) && contains(tab,Player.X)) 
                allBoards[boardCode] = null; // grille remportée non uniforme, on laisse tomber
            else allBoards[boardCode] = new Board(tab);
        }
        
        // on initialise les dépendances en commençant par les grilles les plus remplies
        for (int nbEmpty=0; nbEmpty<=9; nbEmpty++) {
            for (int boardCode = 0; boardCode<allBoards.length; boardCode++) {
                Board board = allBoards[boardCode];
                if (board!=null && board.nbEmpty==nbEmpty) {
                    board.init();    
                }
            }
        }
    }
    
}
