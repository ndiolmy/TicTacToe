package core;
import java.io.*;
/**
 * Write a description of class TicTactics here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class TicTactics extends Thread
{
    private final boolean PARANOID_CHECK = false;
    private final boolean DONT_SEND_TO_FULL = false;
    private final boolean NEGASCOUT = true;
    private final boolean SHOW_STATS = true;
    private final boolean SHOW_DETAILED_STATS = false;
    private final boolean SHOW_MISSED_CUTS = false;
    private int boardNum, playedFrom, player;
    private Board[] miniboards = new Board[9];
    private int[] maxiboard = new int[9];
    private int[][][] evals= new int[2][9][9];
    private int[] positionEvals = new int[9];
    private long nodeCount;
    private long optimalCount;
    private long[] betaCutGood = new long[9*9];
    private long[] betaCutBad = new long[9*9];
    private long[] betaCutMovePlacedThird = new long[9*9];
    private long[] betaCutMovePlacedFourthOrWorse = new long[9*9];
    private long[] noBetaCut = new long[9*9];
    private long[] wastedNodes = new long[9*9];
    private long[] otherOwned = new long[9*9];
    private long[] makesRowIsBetter = new long[9*9];
    private long[] alreadyOwnedNotSoGood = new long[9*9];
    private long[] redirectToOwnedIsBetter = new long[9*9];
    private long[] takeBoardNotSoGood = new long[9*9];
    private long[] shouldHaveRedirected = new long[9*9];
    private long[] shouldHaveTakenBoard = new long[9*9];
    private long[] dontHaveAClue = new long[9*9];
    private ArrayStack moveStack = new ArrayStack(120);
    private ArrayStack scoreStack = new ArrayStack(120);
    private int[] boardValues = { 300, 200, 300, 200, 400, 200, 300, 200, 300 };
    private int smallestDepthSolved;
    
    /** 
     * Crée un plateau vide
     */
    public TicTactics()
    {
        for (int i=0; i<9; i++) this.miniboards[i] = Board.board(0);
    }
    
    /**
     * Clone un plateau à partir de 9 mini-grilles
     */
    public TicTactics(Board[] miniboards)
    {
        for (int i=0; i<9; i++)
            this.miniboards[i] = miniboards[i];
    }
    
    /**
     * Crée un plateau à partir de 9 codes de mini-grilles
     */
    public TicTactics(int[] codes)
    {
        for (int i=0; i<9; i++)
            this.miniboards[i] = Board.board(codes[i]);
    }

    /**
     * Crée un plateau en lisant sa représentation dans un fichier.
     * Lit ensuite la position de départ, ou tout un début de partie
     */
    public TicTactics(BufferedReader in) throws IOException, IllegalArgumentException
    {
        this();
        String[] lines = new String[9];
        lines[0] = in.readLine();
        boolean withBorder = lines[0].charAt(0)=='+';
        if (withBorder) {
            for (int j=0; j<3; j++) {
                for (int i=0; i<3; i++)
                    lines[j*3+i] = in.readLine().substring(1);
                in.readLine();
            }
        } else
            for (int i=1; i<9; i++) lines[i]= in.readLine();
        String[] boardImage = new String[3];
        int[] tab = new int[9];
        int size = withBorder ? 4 : 3;
        for (int y=0; y<3; y++) {
            for (int x=0; x<3; x++) {
                for (int line=0; line<3; line++) 
                    boardImage[line]= lines[y*3+line].substring(x*size,(x+1)*size);
                for (int line=0; line<3; line++)
                    for (int col=0; col<3; col++)
                        tab[line*3+col] = Player.player(boardImage,line,col);
                Board board = Board.board(tab);
                if (board==null) throw new IllegalArgumentException();
                miniboards[y*3+x] = board;
            }
        }

        this.boardNum = Position.readPosition(in.readLine());
        String line = in.readLine();
        try {
            playedFrom = Position.readPosition(line);
            player = Player.readTurn(in);
        } catch (Exception e) {
            playedFrom = -1;
            do {
                player = Player.readTurn(line);
                int position = Position.readPosition(line.substring(2));
                play(boardNum,position,player);
                playedFrom = boardNum;
                boardNum = position;
                line = in.readLine();
            } while (line != null );
            player = Player.other(player);
        }
    }

    /**
     * Crée un plateau en clônant un autre
     */
    public TicTactics(TicTactics other)
    {
        this.miniboards = new Board[9];
        for (int i=0; i<9; i++) this.miniboards[i] = other.miniboards[i];
    }
            
    public Board miniboard(int boardNum) { return miniboards[boardNum]; }
    public Board[] miniboards() { return miniboards; }
    public int[][] firstMoveEvals() { return evals[0]; }
    public int[][] answerEvals() { return evals[1]; }
    public long nodeCount() { return nodeCount; }
    public void resetNodeCount() { nodeCount=0; }
    public int boardNum() { return boardNum; }
    public int playedFrom() { return playedFrom; }
    public int player() { return player; }
        
    public int nbOfAlignments(int player)
    {
      return
      ( (miniboards[0].owner() & miniboards[1].owner() & miniboards[2].owner() & player)
       +(miniboards[3].owner() & miniboards[4].owner() & miniboards[5].owner() & player)
       +(miniboards[6].owner() & miniboards[7].owner() & miniboards[8].owner() & player)
       +(miniboards[0].owner() & miniboards[3].owner() & miniboards[6].owner() & player)
       +(miniboards[1].owner() & miniboards[4].owner() & miniboards[7].owner() & player)
       +(miniboards[2].owner() & miniboards[5].owner() & miniboards[8].owner() & player)
       +(miniboards[0].owner() & miniboards[4].owner() & miniboards[8].owner() & player)
       +(miniboards[2].owner() & miniboards[4].owner() & miniboards[6].owner() & player)
      )/player;
    }
    
    public int finalEval(int player)
    {
        int advers = Player.other(player);
        int both = Player.BOTH;
        int[] maxiboard = this.maxiboard;
        for (int i=0; i<9; i++) maxiboard[i]=miniboards[i].owner();
        // NW-SE diagonal
        int line = maxiboard[0] & maxiboard[4] & maxiboard[8];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
        // NE-SW diagonal
        line = maxiboard[2] & maxiboard[4] & maxiboard[6];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
        // first column
        line = maxiboard[0] & maxiboard[3] & maxiboard[6];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
        // first row
        line = maxiboard[0] & maxiboard[1] & maxiboard[2];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
        // second column
        line = maxiboard[1] & maxiboard[4] & maxiboard[7];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
        // second row
        line = maxiboard[3] & maxiboard[4] & maxiboard[5];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
        // third column
        line = maxiboard[2] & maxiboard[5] & maxiboard[8];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
        // third row
        line = maxiboard[6] & maxiboard[7] & maxiboard[8];
        if (line!=0) {
            if (line == both) return Eval.DRAW;
            if (line == player) return Eval.WIN;
            if (line == advers) return Eval.LOSE;
        }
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
            return Eval.DRAW;
        
        return Eval.NOT_SET;
    }

    public boolean isWonBy(int player)
    {
      return 
         (miniboards[0].owner() & miniboards[1].owner() & miniboards[2].owner() & player) != 0
      || (miniboards[3].owner() & miniboards[4].owner() & miniboards[5].owner() & player) != 0
      || (miniboards[6].owner() & miniboards[7].owner() & miniboards[8].owner() & player) != 0
      || (miniboards[0].owner() & miniboards[3].owner() & miniboards[6].owner() & player) != 0
      || (miniboards[1].owner() & miniboards[4].owner() & miniboards[7].owner() & player) != 0
      || (miniboards[2].owner() & miniboards[5].owner() & miniboards[8].owner() & player) != 0
      || (miniboards[0].owner() & miniboards[4].owner() & miniboards[8].owner() & player) != 0
      || (miniboards[2].owner() & miniboards[4].owner() & miniboards[6].owner() & player) != 0;
    }

    public int finalEval(int boardNum, int position, int player)
    {        
        Board board = miniboards[boardNum];
        if (board.isOwned()) return Eval.NOT_SET; // rien ne change en jouant dans cette grille
        
        Board resultingBoard = board.resultingBoard(position,player);
        if (!resultingBoard.isOwned()) return Eval.NOT_SET; // la grille n'est pas remportée, rien ne change
        
        miniboards[boardNum] = resultingBoard;
        int finalEval = finalEval(player);
        miniboards[boardNum] = board;
        return finalEval;
    }   
    
    public int finalEval(MaxiBoard maxiBoard, int boardNum, Board oldBoard, int position, int player)
    {
        int boardOwner = oldBoard.resultingBoard(position,player).owner();
        return maxiBoard.resultingMaxiBoard(boardNum,boardOwner).eval(player);
    }

    public void print()
    {
        miniboards[0].printLine(0); miniboards[1].printLine(0); miniboards[2].printLine(0); System.out.println();
        miniboards[0].printLine(1); miniboards[1].printLine(1); miniboards[2].printLine(1); System.out.println();
        miniboards[0].printLine(2); miniboards[1].printLine(2); miniboards[2].printLine(2); System.out.println();
        miniboards[3].printLine(0); miniboards[4].printLine(0); miniboards[5].printLine(0); System.out.println();
        miniboards[3].printLine(1); miniboards[4].printLine(1); miniboards[5].printLine(1); System.out.println();
        miniboards[3].printLine(2); miniboards[4].printLine(2); miniboards[5].printLine(2); System.out.println();
        miniboards[6].printLine(0); miniboards[7].printLine(0); miniboards[8].printLine(0); System.out.println();
        miniboards[6].printLine(1); miniboards[7].printLine(1); miniboards[8].printLine(1); System.out.println();
        miniboards[6].printLine(2); miniboards[7].printLine(2); miniboards[8].printLine(2); System.out.println();
    }

    public double probaWinAlignment(int player, int board1, int board2, int board3)
    {
        double probaPlayerPlaysInBoard1 = 0.5, probaAdvPlaysInBoard1 = 0.5;
        double probaPlayerPlaysInBoard2 = 0.5, probaAdvPlaysInBoard2 = 0.5;
        double probaPlayerPlaysInBoard3 = 0.5, probaAdvPlaysInBoard3 = 0.5;
        
        if (!miniboards[board1].isOwned() && miniboards[board1].getBest(player)==board2) { probaPlayerPlaysInBoard2 = 0.25; probaAdvPlaysInBoard2 = 0.75; }
        if (!miniboards[board1].isOwned() && miniboards[board1].getBest(player)==board3) { probaPlayerPlaysInBoard3 = 0.25; probaAdvPlaysInBoard3 = 0.75; }
        if (!miniboards[board1].isOwned() && miniboards[board2].getBest(player)==board1) { probaPlayerPlaysInBoard1 = 0.25; probaAdvPlaysInBoard1 = 0.75; }        
        if (!miniboards[board1].isOwned() && miniboards[board2].getBest(player)==board3) { probaPlayerPlaysInBoard3 = 0.25; probaAdvPlaysInBoard3 = 0.75; }
        if (!miniboards[board1].isOwned() && miniboards[board3].getBest(player)==board1) { probaPlayerPlaysInBoard1 = 0.25; probaAdvPlaysInBoard1 = 0.75; }
        if (!miniboards[board1].isOwned() && miniboards[board3].getBest(player)==board2) { probaPlayerPlaysInBoard2 = 0.25; probaAdvPlaysInBoard2 = 0.75; }
        
        return
            (probaPlayerPlaysInBoard1*miniboards[board1].getProbaWinIfPlay(player) + probaAdvPlaysInBoard1*miniboards[board1].getProbaWinIfAdvPlay(player))
          * (probaPlayerPlaysInBoard2*miniboards[board2].getProbaWinIfPlay(player) + probaAdvPlaysInBoard2*miniboards[board2].getProbaWinIfAdvPlay(player))
          * (probaPlayerPlaysInBoard3*miniboards[board3].getProbaWinIfPlay(player) + probaAdvPlaysInBoard3*miniboards[board3].getProbaWinIfAdvPlay(player));
    }
    
    private final double[] playerEvals = new double[9];
    private final double[] adversEvals = new double[9];
    public int evalPosition(int player, int playedPosition, int playedFrom)
    {
        for (int i=0; i<9; i++) playerEvals[i] = miniboards[i].getProbaWin(player);
//        playerEvals[playedPosition] = miniboards[playedPosition].getProbaWinComingFrom(playedFrom,player);

        double Pa =
            1.0 -   (1.0 - probaWinAlignment(player,Position.NW,Position.N,Position.NE))
                  * (1.0 - probaWinAlignment(player,Position.W,Position.C,Position.E))
                  * (1.0 - probaWinAlignment(player,Position.SW,Position.S,Position.SE))
                  * (1.0 - probaWinAlignment(player,Position.NW,Position.W,Position.SW))
                  * (1.0 - probaWinAlignment(player,Position.N,Position.C,Position.S))
                  * (1.0 - probaWinAlignment(player,Position.NE,Position.E,Position.SE))
                  * (1.0 - probaWinAlignment(player,Position.NW,Position.C,Position.SE))
                  * (1.0 - probaWinAlignment(player,Position.SW,Position.C,Position.NE));
/*
        double Pb = 
            1.0 -   (1.0 - adversEvals[0]*adversEvals[1]*adversEvals[2])
                  * (1.0 - adversEvals[3]*adversEvals[4]*adversEvals[5])
                  * (1.0 - adversEvals[6]*adversEvals[7]*adversEvals[8])
                  * (1.0 - adversEvals[0]*adversEvals[3]*adversEvals[6])
                  * (1.0 - adversEvals[1]*adversEvals[4]*adversEvals[7])
                  * (1.0 - adversEvals[2]*adversEvals[5]*adversEvals[8])
                  * (1.0 - adversEvals[0]*adversEvals[4]*adversEvals[8])
                  * (1.0 - adversEvals[2]*adversEvals[4]*adversEvals[6]);
*/
        // Probabilité que les deux joueurs fassent un alignement : Pa*Pb
        // Probabilité de victoire de A : Pa*(1-Pb)
        // Probabilité de victoire de B : Pb*(1-Pa)
        // Probabilité qu'aucun alignement ne se fasse: (1-Pa)*(1-Pb)
        return (int)(1000.0*Pa)+1;
    }

    // donner un score immédiat à chaque coup possible (très grossier pour le petit alphabeta qui calcule le quickScore)
    // et renvoyer le meilleur score trouvé
    private int simpleScores(int[] score, int player, int otherPlayer, int boardNum, int playedFrom)
    {
        Board board=miniboards[boardNum];
        boolean isOwned = board.isOwned();
        int owner = board.owner();
        boolean returnAllowed = board.remaining()==1;
        if (returnAllowed || board.remaining()==2 && playedFrom!=-1 && board.isEmpty(playedFrom)) { // une seule case possible
            for (int position=0; position<9; position++) {
                score[position]=Eval.NOT_SET;
                if (!board.isEmpty(position)) continue;
                if (position==playedFrom && !returnAllowed) continue;
                score[position]=10000; // on ne cherche pas à calculer le score, c'est un coup forcé
            }
            if (PARANOID_CHECK) {
                for (int position=0; position<9; position++)
                    if (score[position]!=Eval.NOT_SET && !board.isEmpty(position))
                        System.out.println("Error : returns a score on an occupied position");
            }
            return 10000;
        }
        int scoreMax = Eval.NOT_SET;
        for (int position=0; position<9; position++) {
            score[position]=Eval.NOT_SET;
            if (!board.isEmpty(position)) continue;
            if (position==playedFrom && !returnAllowed) continue; // nouvelle règle: pas de retour sauf si seule case possible
            int casesPossibles = miniboards[position].remaining();
            if (casesPossibles>1 && miniboards[position].isEmpty(boardNum)) casesPossibles--;
            int simpleScore = 0;
            if (casesPossibles==1)                   simpleScore +=   5000;
            if (casesPossibles==2)                   simpleScore +=   2000;
            if (miniboards[position].isFull()) {
                if (DONT_SEND_TO_FULL) continue;
                else
                                                     simpleScore -= 100000; // mais surtout ne pas envoyer vers une grille pleine
            }
            if (miniboards[position].isOwned())      simpleScore +=  10000; // mais envoyer vers une grille déjà prise, oui
            if (!isOwned && board.resultingBoard(position,player).isOwned()) {
                if (position==boardNum)              simpleScore +=  10000; // prendre la grille et en plus obliger l'adv a rejouer dedans
                else                                 simpleScore +=   1000; // prendre une grille, pourquoi pas
            }
            for (int next = 0; next<9; next++) {
                if (!miniboards[position].isEmpty(next)) continue;
                if (next==boardNum && miniboards[position].remaining()>1) continue;
                if (miniboards[next].isFull() && casesPossibles==1) 
                                                     simpleScore += 100000; // oblige l'adv à nous envoyer vers une grille pleine
                if (miniboards[next].isOwned()
                || (next==position && miniboards[next].resultingBoard(next,otherPlayer).isOwned())) {    
                                                     simpleScore -=   9000; break;  // éviter que l'adv ne nous dirige vers une grille prise
                }
            }
            score[position] = simpleScore - boardValues[position];
            if (score[position]>scoreMax) scoreMax=score[position];
        }
        if (PARANOID_CHECK) {
            for (int position=0; position<9; position++)
                if (score[position]!=Eval.NOT_SET && !board.isEmpty(position))
                    System.out.println("Error : returns a score on an occupied position");
        }
        return scoreMax;
    }

    // Calcule une première évaluation des coups, sur 3 niveaux
    private void quickScores(int limit, int[] score, int player, int otherPlayer, int boardNum, int playedFrom)
    {
        Board board=miniboards[boardNum];
        boolean isOwned = board.isOwned();
        int owner = board.owner();
        boolean returnAllowed = board.remaining()==1;
        if (returnAllowed || board.remaining()==2 && playedFrom!=-1 && board.isEmpty(playedFrom)) { 
            // une seule case possible
            for (int position=0; position<9; position++) {
                score[position]=Eval.NOT_SET;
                if (!board.isEmpty(position)) continue;
                if (position==playedFrom && !returnAllowed) continue;
                score[position]=1; // on ne cherche pas à calculer le score, c'est un coup forcé
            }
            if (PARANOID_CHECK) {
                for (int position=0; position<9; position++)
                    if (score[position]!=Eval.NOT_SET && !board.isEmpty(position))
                        System.out.println("Error : returns a score on an occupied position");
            }
            return;
        }
        for (int position=0; position<9; position++) {
            score[position]=Eval.NOT_SET;
            if (!board.isEmpty(position)) continue;
            if (position==playedFrom && !returnAllowed) continue;
            score[position] = finalEval(boardNum,position,player);
            if (score[position] != Eval.NOT_SET) continue;
            // ne s'amuse pas à évaluer un coup qui dirige vers une grille pleine, c'est pas bon et ça prend du temps
            if (miniboards[position].isFull()) {
                if (DONT_SEND_TO_FULL) continue;
                else score[position]=-1000; 
            } else {
                miniboards[boardNum] = board.resultingBoard(position,player);
                score[position] = -limitedDepthAlphabeta(Eval.LOSE,Eval.WIN,limit,0,otherPlayer,position,boardNum);
                miniboards[boardNum] = board;
            }
        }
        if (PARANOID_CHECK) {
            for (int position=0; position<9; position++)
                if (score[position]!=Eval.NOT_SET && !board.isEmpty(position))
                    System.out.println("Error : returns a score on an occupied position");
        }
    }

    
    // retourne le meilleur coup heuristique
    public int bestGuess(int depth, Eval score,int player, int boardNum, int playedFrom)
    {
        int[] scores = scoreStack.allocArray();
        quickScores(depth,scores,player,Player.other(player),boardNum,playedFrom);
        int bestScore = Eval.NOT_SET;
        int bestGuess = -1;
        for (int j=0; j<9; j++) {
            if (scores[j]>bestScore) {
                bestScore = scores[j];
                bestGuess = j;
            }
        }
        scoreStack.releaseArray();
        if (score!=null) score.set(bestScore);
        return bestGuess;
    }
        
    // cherche les coups possibles et les trie
    private int[] sortMoves(int[] moves, int limit, int depth, int player, int otherPlayer, int boardNum, int playedFrom)
    {
        int[] scores = scoreStack.allocArray();
        if (limit<=3) { // on est train de trier les coups pour l'alphabeta qui trie les coups !
            simpleScores(scores,player,otherPlayer,boardNum,playedFrom);
        } else {
            // si l'évaluation rapide de type tactique n'est pas probante, on appelle l'évaluation positionnelle
            if (simpleScores(scores,player,otherPlayer,boardNum,playedFrom)<5000)
                if (depth<63 && depth < limit-9) // l'évaluation positionnelle n'est intéressante qu'au début
                    quickScores(3,scores,player,otherPlayer,boardNum,playedFrom);
        }
        for (int i=0; i<9; i++) {
            int bestScore = Eval.NOT_SET;
            int bestMove = -1;
            for (int j=0; j<9; j++) {
                if (scores[j]>bestScore) {
                    bestScore = scores[j];
                    bestMove = j;
                }
            }
            moves[i] = bestMove;
            if (bestMove<0) break; // fini, il ne reste que des Eval.NOT_SET
            scores[bestMove] = Eval.NOT_SET;
        }
        if (PARANOID_CHECK) {
            Board board = miniboards[boardNum];
            for (int i=0; i<9 && moves[i]!=-1; i++) {
                int position = moves[i];
                if (!board.isEmpty(position))
                    System.out.println("Error : returns one move on an occupied position");
            }
        }
        scoreStack.releaseArray();
        return moves;
    }
    
    public int chooseBestBoard(int player, int playedFrom)
    {
        int bestNum = -1;
        int bestScore = -Integer.MAX_VALUE;
        for (int boardNum=0; boardNum<9; boardNum++) {
            Board board = miniboards[boardNum];
            boolean returnAllowed = board.remaining()==1;
            if (board.isFull()) continue; // impossible de jouer dans celui-là
            int score = 0;
            if (board.isOwned()) score -= 1000; // inutile de jouer dans une grille déjà remportée
            else {
                score = -10000; // au cas où tous les coups possibles envoient vers une grille pleine
                for (int position=0; position<9; position++) {
                    if (!board.isEmpty(position)) continue;
                    if (position==playedFrom && !returnAllowed) continue;
                    if (miniboards[position].isOwned() && !miniboards[position].isFull()) { score = 1000; break; } // envoyer vers une grille déjà remportée, oui
                    if (board.resultingBoard(position,player).isOwned()) score = 500; // ou remporter la grille
                    else if (score<0 && !miniboards[position].isFull()) score=0; // coup sans avantage
                }
            }
            if (score>bestScore) { bestScore=score; bestNum=boardNum; }
        }
        if (PARANOID_CHECK) {
            if (bestNum==-1) {
                System.out.println("Error : no best board found"); System.exit(1);
            }
            if (miniboards[bestNum].isFull()) {
                System.out.println("Error : chooseBestBoard returns full board"); System.exit(1);
            }
        }
        return bestNum;
    }
    
    /*
     * dans cette méthode, on va jusqu'au fond en profondeur,
     * il n'y a que 3 évaluations possibles (WIN,LOSE,DRAW)
     */
    public int alphabeta(MaxiBoard maxiBoard, int depth, int alpha, int beta, int player, int boardNum, int playedFrom)
    {
        Board board = miniboards[boardNum];
        if (board.isFull()) { // rappelle l'alphabeta sur tous les tableaux non pleins
            int max=Eval.LOSE;
            int bestBoardNum = chooseBestBoard(player,playedFrom);
            int otherNum = bestBoardNum;
            do {
                if (!miniboards[otherNum].isFull()) {
                    int oneMax = alphabeta(maxiBoard,depth,alpha,beta,player,otherNum,playedFrom);
                    if (oneMax>max) max=oneMax;
                    if (max>=beta) break;
                }
                otherNum++;
                if (otherNum==9) otherNum=0;
            } while (otherNum!=bestBoardNum);
            return max;
        }
        nodeCount++;
        int otherPlayer = Player.other(player);
        boolean returnAllowed = board.remaining()==1;
        int[] sortedMoves = moveStack.allocArray();
        sortMoves(sortedMoves,Integer.MAX_VALUE,depth,player,otherPlayer,boardNum,playedFrom);
        for (int move=0; move<9; move++) {
            int position = sortedMoves[move];
            if (position==-1) break;
            Board resultingBoard = board.resultingBoard(position,player);
            MaxiBoard newMaxiBoard = maxiBoard.resultingMaxiBoard(boardNum,resultingBoard.owner());
            int eval = newMaxiBoard.eval(player);
            if (eval==Eval.NOT_SET) {
                miniboards[boardNum] = resultingBoard;
                if (move!=0) { // NEGASCOUT
                    eval = -alphabeta(newMaxiBoard,depth+1,-alpha-1,-alpha,otherPlayer,position,boardNum);
                    if (alpha<eval && eval<beta)
                    eval = -alphabeta(newMaxiBoard,depth+1,-beta,-alpha,otherPlayer,position,boardNum);
                } else eval = -alphabeta(newMaxiBoard,depth+1,-beta,-alpha,otherPlayer,position,boardNum);
                miniboards[boardNum] = board;
            }
            if (eval>alpha) alpha=eval;
            if (alpha>=beta) break;  // coupure alphabeta : inutile de regarder les autres coups
        }
        moveStack.releaseArray();
        /*
        if (depth<smallestDepthSolved) {
            System.out.println(this.boardNum+" depth "+depth+" ("+Player.toString(player)+"): "+Eval.toString(-alpha));
            smallestDepthSolved = depth;
        }
        */
        return alpha;
    }

    private void buildStats(int move, int[] sortedMoves, int depth)
    {
        /*
                {

                        if (move==0) betaCutGood[depth]++;
                        else {
                            betaCutBad[depth]++; 
                            int first = sortedMoves[0];
                            if (move>=3) betaCutMovePlacedFourthOrWorse[depth]++;
                            if (move==1) betaCutMovePlacedThird[depth]++;
                            wastedNodes[depth]+=optimalCountBefore-optimalCountAtStart; 
                            optimalCount = optimalCountAtStart + (optimalCount-optimalCountBefore);
                            if (miniboards[first].isOwned()) { // le choix du premier coup redirigeait pourtant vers un tableau déjà pris
                                if (miniboards[position].isOwned()) otherOwned[depth]++; // ... mais celui-là aussi
                                else if (!isOwned && board.makesRow(position,player)) makesRowIsBetter[depth]++; // c'était mieux de prendre le tableau
                                else alreadyOwnedNotSoGood[depth]++;
                            } else if (!isOwned && board.makesRow(first,player)) { // on n'a pas redirigé vers un tableau déjà pris, mais on a pris le tableau
                                if (miniboards[position].isOwned()) redirectToOwnedIsBetter[depth]++; // on aurait dû rediriger vers ce tableau pourtant
                                else takeBoardNotSoGood[depth]++;
                            } else { // on n'a pas redirigé vers un tableau déjà pris, et on n'a pas pris
                                if (miniboards[position].isOwned()) shouldHaveRedirected[depth]++; //  on aurait dû rediriger vers ce tableau pourtant
                                else if (!isOwned && board.makesRow(position,player)) shouldHaveTakenBoard[depth]++; // on aurait dû prendre le tableau
                                else dontHaveAClue[depth]++;
                            }
                        }
                    }
*/
}

    /*
     * Dans cette méthode, on va jusqu'à la profondeur spécifiée,
     * il y a 4 évaluations possibles : WIN, LOSE, DRAW et UNDEF
     */
    public int limitedDepthSolveAlphabeta(int alpha, int beta, int limit, int depth, int player, int boardNum, int playedFrom)
    {
        Board board = miniboards[boardNum];
        int otherPlayer = Player.other(player);
        if (depth==limit) return Eval.UNDEF;
        if (board.isFull()) { // rappelle l'alphabeta sur tous les tableaux non pleins
            int max=Eval.LOSE;
            int bestBoardNum = chooseBestBoard(player,playedFrom);
            int otherNum = bestBoardNum;
            do {
                if (!miniboards[otherNum].isFull()) {
                    int oneMax = limitedDepthSolveAlphabeta(alpha,beta,limit,depth,player,otherNum,playedFrom);
                    max = Eval.max(oneMax,max);
                    if (max>=beta) break;
                }
                otherNum++;
                if (otherNum==9) otherNum=0;
            } while (otherNum!=bestBoardNum);
            return max;
        }
        nodeCount++;
        int eval;
        boolean returnAllowed = board.remaining()==1;
        int[] sortedMoves = moveStack.allocArray();
        sortMoves(sortedMoves,limit,depth,player,otherPlayer,boardNum,playedFrom);
        for (int move=0; move<9; move++) {
            int position = sortedMoves[move];
            if (position==-1) break;
            if ((eval=finalEval(boardNum,position,player))==Eval.NOT_SET) {
                miniboards[boardNum] = board.resultingBoard(position,player);
                if (NEGASCOUT && move!=0) {
                    eval = -limitedDepthSolveAlphabeta(-alpha-1,-alpha,limit,depth+1,otherPlayer,position,boardNum);
                    if (alpha<eval && eval<beta)
                        eval = -limitedDepthSolveAlphabeta(-beta,-alpha,limit,depth+1,otherPlayer,position,boardNum); 
                } else
                    eval = -limitedDepthSolveAlphabeta(-beta,-alpha,limit,depth+1,otherPlayer,position,boardNum);  // coupure alpha due au max
                miniboards[boardNum] = board;
            }
            alpha = Eval.max(alpha,eval);
            if (alpha>=beta) break; // coupure alphabeta : inutile de regarder les autres coups
        }
        moveStack.releaseArray();
        return alpha;
    }

    /*
     * dans cette méthode, on va jusqu'à la profondeur spécifiée et on évalue la position,
     * on a les évaluations WIN, LOSE, DRAW plus toutes les valeurs de 1 à 1000 ou de -1000 à -1
     */
    public int limitedDepthAlphabeta(int alpha, int beta, int limit, int depth, int player, int boardNum, int playedFrom)
    {
        Board board = miniboards[boardNum];
        int otherPlayer = Player.other(player);
        if (depth==limit) return evalPosition(player,boardNum,playedFrom);
        if (board.isFull()) { // rappelle l'alphabeta sur tous les tableaux non pleins
            int max=Eval.LOSE;
            int bestBoardNum = chooseBestBoard(player,playedFrom);
            int otherNum = bestBoardNum;
            do {
                if (!miniboards[otherNum].isFull()) {
                    int oneMax = limitedDepthAlphabeta(alpha,beta,limit,depth,player,otherNum,playedFrom);
                    max = Eval.max(oneMax,max);
                    if (max>=beta) break;
                }
                otherNum++;
                if (otherNum==9) otherNum=0;
            } while (otherNum!=bestBoardNum);
            return max;
        }
        nodeCount++;
        boolean returnAllowed = board.remaining()==1;
        int[] sortedMoves = moveStack.allocArray();
        sortMoves(sortedMoves,limit,depth,player,otherPlayer,boardNum,playedFrom);
        for (int move=0; move<9; move++) {
            int position = sortedMoves[move];
            if (position==-1) break;
            int eval=finalEval(boardNum,position,player);
            if (eval==Eval.NOT_SET) {
                miniboards[boardNum] = board.resultingBoard(position,player);
                if (NEGASCOUT && move!=0) {
                    eval = -limitedDepthAlphabeta(-alpha-1,-alpha,limit,depth+1,otherPlayer,position,boardNum);
                    if (alpha<eval && eval<beta)
                        eval = -limitedDepthAlphabeta(-beta,-alpha,limit,depth+1,otherPlayer,position,boardNum); 
                } else
                    eval = -limitedDepthAlphabeta(-beta,-alpha,limit,depth+1,otherPlayer,position,boardNum);  // coupure alpha due au max
                miniboards[boardNum] = board;
            }
            alpha = Eval.max(alpha,eval);
            if (alpha>=beta) break; // coupure alphabeta : inutile de regarder les autres coups
        }
        moveStack.releaseArray();
        return alpha;
    }
    
    // fait un minimax sur les premiers niveaux, puis un alphabeta
    public int limitedDepthMinimax(int level, int depth, int player, int boardNum, int playedFrom, boolean store, int me)
    {
        if (depth>=evals.length) return limitedDepthAlphabeta(Eval.LOSE,Eval.WIN,level,depth,player,boardNum,playedFrom);
        Board board = miniboards[boardNum];
        if (board.isFull()) {
            int max=Eval.LOSE;
            for (int otherNum=0; otherNum<9; otherNum++) {
                if (miniboards[otherNum].isFull()) continue; // skip full boards
                int oneMax = limitedDepthMinimax(level,depth,player,otherNum,playedFrom,depth==0?true:false,me);
                max = Eval.max(oneMax,max);
            }
            return max;
        }
        int eval, max=Eval.LOSE;
        int otherPlayer = Player.other(player);
        boolean isOwned = board.isOwned();
        boolean returnAllowed = board.remaining()==1;
        for (int position=0; position<9; position++) {
            if (!board.isEmpty(position)) continue;
            if (position==playedFrom && !returnAllowed) continue; // nouvelle règle: pas de retour sauf si seule case possible
            if ((eval=finalEval(boardNum,position,player))==Eval.NOT_SET) {
                miniboards[boardNum] = board.resultingBoard(position,player);
                // un minimax aux premiers niveaux
                eval = -limitedDepthMinimax(level,depth+1,otherPlayer,position,boardNum,store,me);
                miniboards[boardNum] = board;
            }
            if (store) evals[depth][boardNum][position] = eval;
            max = Eval.max(eval,max);
        }
        return max;
    }
    
    public void clearEvals()
    {
        for (int level=0; level<evals.length; level++)
            for (int board=0; board<9; board++)
                for (int pos=0; pos<9; pos++)
                    evals[level][board][pos]=Eval.NOT_SET;
    }
    

    public void play(int boardNum, int position, int player)
    {
        miniboards[boardNum] = miniboards[boardNum].resultingBoard(position,player);
    }
    
    public void unset(int boardNum, int position)
    {
        miniboards[boardNum] = miniboards[boardNum].remove(position);
    }

    /*
    private void updateBoards()
    {
        Board[] boards = miniboards;
        miniboards= new Board[9];
        for (int i=0; i<9; i++) this.miniboards[i] = new Board();

        for (int boardNum=0; boardNum<9; boardNum++)
            for (int position=0; position<9; position++)
                play(boardNum,position,boards[boardNum].player(position));
    }
*/
    public int solve(int alpha, int beta, int boardNum, int position, int player, boolean printNodeStat)
    {
        resetNodeCount();
        int eval;
        smallestDepthSolved=Integer.MAX_VALUE;
        int nbPlayed = 0;
        for (int i=0; i<9; i++) nbPlayed += 9-miniboards[i].remaining();
        Board board = miniboards[boardNum];
        miniboards[boardNum] = board.resultingBoard(position,player);
        MaxiBoard maxiBoard = MaxiBoard.maxiBoard(miniboards);
        eval = -alphabeta(maxiBoard,nbPlayed,-beta,-alpha,Player.other(player),position,boardNum);
        miniboards[boardNum] = board;

        if (SHOW_DETAILED_STATS && printNodeStat) {
          System.out.println(Position.toString(position)+"\t\t("+nodeCount+" nodes computed, optimal was "+optimalCount+")");
          for (int level=0; level<81; level++) {
              if (betaCutGood[level]+betaCutBad[level]+noBetaCut[level]==0) continue;
              System.out.println("Level "+level);
              System.out.println("Beta cuts found : "+betaCutGood[level]);
              System.out.print("Missed beta cuts : "+betaCutBad[level]);
              if (betaCutBad[level]>0) {
                  System.out.println("\t\t("+wastedNodes[level]+" wasted nodes)");
                  System.out.println("Beta cut moves ranked third : "+betaCutMovePlacedThird[level]);
                  System.out.println("Beta cut moves ranked fourth or worse : "+betaCutMovePlacedFourthOrWorse[level]);
                  System.out.println("Reasons : ");
                  if (otherOwned[level]>0) System.out.println("\tSeveral redirections to already owned boards : "+otherOwned[level]);
                  if (makesRowIsBetter[level]>0) System.out.println("\tHave redirected but it would have been better to take board : "+makesRowIsBetter[level]);
                  if (alreadyOwnedNotSoGood[level]>0) System.out.println("\tRedirecting to already owned board not so good : "+alreadyOwnedNotSoGood[level]);
                  if (redirectToOwnedIsBetter[level]>0) System.out.println("\tHave taken board but it would have been better to redirect to owned board : "+redirectToOwnedIsBetter[level]);
                  if (takeBoardNotSoGood[level]>0) System.out.println("\tTaking board not so good : "+takeBoardNotSoGood[level]);
                  if (shouldHaveRedirected[level]>0) System.out.println("\tShould have redirected to owned board : "+shouldHaveRedirected[level]);
                  if (shouldHaveTakenBoard[level]>0) System.out.println("\tShould have taken board : "+shouldHaveTakenBoard[level]);
                  if (dontHaveAClue[level]>0) System.out.println("\tDon't have a clue : "+dontHaveAClue[level]);
              } else System.out.println();
              System.out.println();
          }
        }
        else if (SHOW_STATS && printNodeStat) System.out.println(Position.toString(position)+"\t\t("+nodeCount+" nodes computed)");
        return eval;
    }

    public int limitedDepthSolve(int boardNum, int position, int player, int level)
    {
        resetNodeCount();
        int eval;
        if ((eval=finalEval(boardNum,position,player))==Eval.NOT_SET) {
            Board board = miniboards[boardNum];
            miniboards[boardNum] = board.resultingBoard(position,player);
            eval = -limitedDepthSolveAlphabeta(Eval.LOSE,Eval.WIN,level,0,Player.other(player),position,boardNum);
            miniboards[boardNum] = board;
        }
        return eval;
    }

/*
    public EvalTree buildEvalTree(int boardNum, int playedFrom, int player, int depth)
    {
        if (depth==0) return null;
        Board board = miniboards[boardNum];
        EvalTree root = new EvalTree();
        int otherPlayer = Player.other(player);
        if (board.isFull()) { // construit un arbre à partir des arbres de toutes les autres grilles
            for (int otherNum=0; otherNum<9; otherNum++) {
                if (!miniboards[otherNum].isFull())
                    root.branch[otherNum] = buildEvalTree(otherNum,playedFrom,player,depth);
            }
            return root;
        }
        boolean returnAllowed = board.remaining()==1;
        for (int position=0; position<9; position++) {
            if (!board.isEmpty(position)) continue;
            if (position==playedFrom && !returnAllowed) continue;
            root.branch[position] = buildEvalTree(position,boardNum,Player.other(player),depth-1);
        }
        return root;
    }
*/

    /*
     * Pour cette méthode, on va jusqu'au fond en profondeur et il n'y a que 3 évaluations possibles (WIN,LOSE,DRAW)
     * Mais tant que le nb de coups joués est faible, on n'évalue qu'un seul coup pour moi,
     * on sait donc qu'on peut au moins avoir le résultat final, peut-être mieux si les coups choisis pour moi
     * n'étaient pas les meilleurs...
     */
    public int proveDrawOrBetter(MaxiBoard maxiBoard,int depth, int alpha, int beta, int player, int boardNum, int playedFrom)
    {
        if (depth>=34) return alphabeta(maxiBoard,depth,alpha,beta,player,boardNum,playedFrom);
        Board board = miniboards[boardNum];
        if (board.isFull()) { // choisis un tableau non vide pour y jouer
            boardNum = chooseBestBoard(player,playedFrom);
            board = miniboards[boardNum];
        }
        nodeCount++;
        int otherPlayer = Player.other(player);
        boolean returnAllowed = board.remaining()==1;
        int position=bestGuess(20,null,player,boardNum,playedFrom);
        miniboards[boardNum] = board.resultingBoard(position,player);
        MaxiBoard newMaxiBoard = maxiBoard.resultingMaxiBoard(boardNum,miniboards[boardNum].owner());
        int eval = -proveAux(newMaxiBoard,depth+1,-beta,-alpha,otherPlayer,position,boardNum);
        miniboards[boardNum] = board;
        return eval;
    }

    /*
     * Méthode identique à alphabeta, mais pour le niveau suivant on appelle proveDrawOrBetter
     */
    public int proveAux(MaxiBoard maxiBoard, int depth, int alpha, int beta, int player, int boardNum, int playedFrom)
    {
        Board board = miniboards[boardNum];
        if (board.isFull()) { // rappelle l'alphabeta sur tous les tableaux non pleins
            int max=Eval.LOSE;
            int bestBoardNum = chooseBestBoard(player,playedFrom);
            int otherNum = bestBoardNum;
            do {
                if (!miniboards[otherNum].isFull()) {
                    int oneMax = proveAux(maxiBoard,depth,alpha,beta,player,otherNum,playedFrom);
                    if (oneMax>max) max=oneMax;
                    if (max>=beta) break;
                }
                otherNum++;
                if (otherNum==9) otherNum=0;
            } while (otherNum!=bestBoardNum);
            return max;
        }
        nodeCount++;
        int otherPlayer = Player.other(player);
        boolean returnAllowed = board.remaining()==1;
        int[] sortedMoves = moveStack.allocArray();
        sortMoves(sortedMoves,Integer.MAX_VALUE,depth,player,otherPlayer,boardNum,playedFrom);
        for (int move=0; move<9; move++) {
            int position = sortedMoves[move];
            if (position==-1) break;
            int eval;
            miniboards[boardNum] = board.resultingBoard(position,player);
            MaxiBoard newMaxiBoard = maxiBoard.resultingMaxiBoard(boardNum,miniboards[boardNum].owner());
            if (move!=0) { // NEGASCOUT
                eval = -proveDrawOrBetter(newMaxiBoard,depth+1,-alpha-1,-alpha,otherPlayer,position,boardNum);
                if (alpha<eval && eval<beta)
                    eval = -proveDrawOrBetter(newMaxiBoard,depth+1,-beta,-alpha,otherPlayer,position,boardNum);
            } else eval = -proveDrawOrBetter(newMaxiBoard,depth+1,-beta,-alpha,otherPlayer,position,boardNum);
            miniboards[boardNum] = board;
            if (eval>alpha) alpha=eval;
            if (alpha>=beta) break;  // coupure alphabeta : inutile de regarder les autres coups
        }
        moveStack.releaseArray();
        return alpha;
    }

    public int lowBoundSolve(int alpha, int beta, int boardNum, int position, int player, boolean printNodeStat)
    {
        resetNodeCount();
        int eval;
        smallestDepthSolved=Integer.MAX_VALUE;
        int nbPlayed = 0;
        for (int i=0; i<9; i++) nbPlayed += 9-miniboards[i].remaining();
        Board board = miniboards[boardNum];
        miniboards[boardNum] = board.resultingBoard(position,player);
        MaxiBoard maxiBoard = MaxiBoard.maxiBoard(miniboards);
        eval = -proveAux(maxiBoard,nbPlayed,-beta,-alpha,Player.other(player),position,boardNum);
        miniboards[boardNum] = board;
        if (SHOW_STATS && printNodeStat) System.out.println(Position.toString(position)+"\t\t("+nodeCount+" nodes computed)");
        return eval;
    }



    public static void main(String[] args) throws IOException
    {
        if (args.length<1) {
            System.out.println("Usage: java TicTactics <gamefile>");
            System.exit(1);
        }
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[0])));
        TicTactics t = new TicTactics(in);
        int boardNum = t.boardNum();
        int playedFrom = t.playedFrom();
        int player = t.player();
        Board board = t.miniboards()[boardNum];
        for (int i=0; i<9; i++)
            System.out.print(t.miniboards()[i].code()+" ");
        System.out.println();
    }
    
    
}
