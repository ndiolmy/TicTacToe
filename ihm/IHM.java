package ihm;
import core.*;
import java.awt.*;
import java.awt.geom.*;
import java.text.DecimalFormat;
import java.io.*;
/**
 * Write a description of class Damier here.
 * 
 * @author (your name) 
 * @version (a version number or a date)
 */
public class IHM
{
    private ImageN6K image;
    private Graphics2D graphics;
    private String title;
    public int size;
    private int me;
    private TicTactics ticTactics;
    private PrintStream log;
    public int turn=Player.X, lastPlayed=-1, boardNum=-1;
    
    public IHM(String title, int me, TicTactics ticTactics) throws IOException
    {
        this.title = title;
        this.image = new ImageN6K(title,700,750);
        this.graphics = (Graphics2D)image.getGraphics();
        this.size = image.getWidth()/9;
        this.me = me;
        this.ticTactics = ticTactics;
        this.log = new PrintStream(title);
    }
    
    public char getChar() { return image.getChar(); }
    
    public void setTitle(String title) { image.setTitle(title); }
    
    private String turnString(int player)
    {
        if (player==me) return "my turn ("+Player.toString(me)+")";
        else return "his turn ("+Player.toString(player)+")";
    }
        
    public int getCaseClicked(Point coords)
    {
        int bouton=2, x=-1, y=-1;
        while (x<0 || x>8 || y<0 || y>8) {
            bouton = image.waitClick(coords);
            if (coords.y > 9*size) return -1;
            coords.x /= size;
            coords.y /= size;
            x=coords.x;
            y=coords.y;
        }
        return bouton;
    }

    public void repaint() 
    {
       int[][] firstMoveEvals = ticTactics.firstMoveEvals();
       int[][] answerEvals = ticTactics.answerEvals();
       Line2D.Double line = new Line2D.Double();
       Ellipse2D.Double circle = new Ellipse2D.Double();
       for (int i=0; i<3; i++) for (int j=0; j<3; j++) {
           int position = j*3+i;
           int owner = ticTactics.miniboards()[position].owner();
           Color color;
           if (owner==Player.EMPTY) color=Color.LIGHT_GRAY;
           else if (owner==Player.BOTH) color=Color.MAGENTA;
           else if (owner==me) color=Color.CYAN;
           else color=Color.RED;
           graphics.setColor(color);
           graphics.fillRect(i*3*size,j*3*size,size*3,size*3);
       }
       graphics.setColor(Color.BLACK);
       for (int i=0; i<=9; i++) {
           graphics.drawLine(i*size,0,i*size,size*9);
           graphics.drawLine(0,i*size,9*size,i*size);
       }
       for (int i=0; i<=3; i++) {
           graphics.fillRect(i*3*size-1,0,2,size*9);
           graphics.fillRect(0,i*3*size-1,9*size,2);
       }
       Stroke oldStroke = graphics.getStroke();
       graphics.setStroke(new BasicStroke(8.0F,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
       for (int x=0; x<9; x++) for (int y=0; y<9; y++) {
           int boardNum = (x/3) + (y/3)*3;
           int position = (x%3) + (y%3)*3;
           switch (ticTactics.miniboards()[boardNum].player(position)) {
               case Player.X : 
                   line.x1 = x*size+size/4; line.x2 = x*size+3*size/4;
                   line.y1 = y*size+size/4; line.y2 = y*size+3*size/4;
                   graphics.draw(line);
                   line.y1 = y*size+3*size/4; line.y2 = y*size+size/4;
                   graphics.draw(line);
                   break;
               case Player.O :
                   circle.height = circle.width = size/2;
                   circle.x = x*size+size/4; circle.y = y*size+size/4;
                   graphics.draw(circle);
                   break;
               case Player.EMPTY:
                   String msg="";
                   int eval1 = firstMoveEvals[boardNum][position];
                   if (eval1!=Eval.NOT_SET) {
                       Font normalFont = graphics.getFont();
                       Font boldFont = normalFont.deriveFont(Font.BOLD,normalFont.getSize()+3);
                       graphics.setFont(boldFont);
                       graphics.drawString(Eval.toString(eval1),x*size+size/6,y*size+size/2);
                       graphics.setFont(normalFont);
                   }
/*
                   int eval2 = answerEvals[boardNum][position];
                   if (eval2!=Eval.NOT_SET) {
                       Font normalFont = graphics.getFont();
                       Font italicFont = normalFont.deriveFont(Font.ITALIC);
                       graphics.setFont(italicFont);
                       graphics.drawString("("+Eval.toString(eval2)+")",x*size+size/6,y*size+5*size/6);
                       graphics.setFont(normalFont);
                   }
*/
                   break;
            }
       }
       graphics.setStroke(oldStroke);
       image.repaint(); 
    }
    
    private void evaluate(int turn, int boardNum, int playedFrom)
    {
        ticTactics.clearEvals();
        int[][] scores = ticTactics.firstMoveEvals();
        Board board = ticTactics.miniboards()[boardNum];
        boolean returnAllowed = board.remaining()==1;
        boolean playAnywhere = board.isFull();
        int playedIn = returnAllowed ? -1 : boardNum; // règle bizarre ou bug : on pourra revenir vers ce tableau si on vient de le compléter
        int nextTurn = Player.other(turn);
        boolean someEvalsNotKnown=true;
        for (int level=1; someEvalsNotKnown && level<50 && getChar()!=0x1B; level++) 
        {         
            setTitle(title+" : calculating "+turnString(turn)+" (level "+level+")...");
            someEvalsNotKnown=false;
            for (int b=0; b<9; b++) {
                if (!playAnywhere && b!=boardNum) continue;
                board = ticTactics.miniboards()[b];
                if (board.isFull()) continue;
                for (int position=0; position<9; position++) {
                    if (!board.isEmpty(position)) continue;
                    if (position==playedFrom && !returnAllowed) continue; // nouvelle règle: pas de retour sauf si seule case possible
                    if (!Eval.isKnown(scores[b][position])) {
                        int eval=ticTactics.finalEval(b,position,turn);
                        if (eval==Eval.NOT_SET) {
                            ticTactics.miniboards()[b] = board.resultingBoard(position,turn);
                            eval = -ticTactics.limitedDepthAlphabeta(Eval.LOSE,Eval.WIN,level,0,nextTurn,position,playedIn);
                            ticTactics.miniboards()[b] = board;
                            if (eval==Eval.WIN) eval+=level;
                            if (eval==Eval.LOSE) eval-=level;
                        }
                        scores[b][position] = eval;
                        if (!Eval.isKnown(eval)) someEvalsNotKnown=true;
                    }
                }
            }
            repaint();
        }
        repaint();
    }
    
    public void initGame()
    {
        Point coords = new Point();
        Board board=null;
        int boardNum, position, color;
        ticTactics.clearEvals();
        repaint();
        setTitle(title+" : Enter X's and O's, click bottom when finished");
        while (true) {
            int bouton = getCaseClicked(coords);
            if (bouton<0) break;
            boardNum = (coords.x/3) + (coords.y/3)*3;
            position = (coords.x%3) + (coords.y%3)*3;
            board = ticTactics.miniboards()[boardNum];
            color = bouton==1 ? Player.X : Player.O;
            if (board.player(position)==color) ticTactics.unset(boardNum,position);
            else { ticTactics.unset(boardNum,position); ticTactics.play(boardNum,position,color); }
            repaint();
        }
        for (int y=0; y<9; y++) {
            for (int x=0; x<9; x++) {
                boardNum = (y/3)*3 + (x/3);
                position = (y%3)*3 + (x%3);
                log.print(Player.toString(ticTactics.miniboards()[boardNum].player(position)));
            }
            log.println();
        }
    }
    public void selectInitialBoard()
    {
        Point coords = new Point();
        setTitle("Click board to play: left for X or right for O");
        int bouton = getCaseClicked(coords);
        this.boardNum = (coords.x/3) + (coords.y/3)*3;
        this.turn = bouton==1 ? Player.X : Player.O;
        log.println(boardNum);
        
        setTitle("Click last played board");
        this.lastPlayed = getCaseClicked(coords)<0 ? -1 : (coords.x/3) + (coords.y/3)*3;
    }
    
    public void firstMove()
    {
        Board[] miniboards = ticTactics.miniboards();
        ticTactics.clearEvals();
        for (int level=7; level<35 && getChar()!=0x1B; level++) 
        {         
            setTitle(title+" : calculating "+turnString(turn)+" (level "+level+")...");
            for (int boardNum=0; boardNum<9; boardNum++) {
                int playedFrom=-1;
                for (int position=0; position<9; position++) {
                    if (!miniboards[boardNum].isEmpty(position)) continue;
                    if (miniboards[boardNum].resultingBoard(position,Player.X).isOwned())
                    playedFrom=position; // empêche de faire un alignement au premier coup
                }
                if (boardNum==4) playedFrom=4; // empêche de jouer au centre
                ticTactics.limitedDepthMinimax(level,0,Player.X,boardNum,playedFrom,true,me);
            }
            repaint();
        }
        setTitle(title+" : Enter "+turnString(turn));
        Point coords = new Point();
        int position;
        do {
            while (getCaseClicked(coords)<0) 
            ;
            boardNum = (coords.x/3) + (coords.y/3)*3;
            position = (coords.x%3) + (coords.y%3)*3;
        } while (miniboards[boardNum].player(position)!=Player.EMPTY);
        ticTactics.play(boardNum,position,turn);
        ticTactics.clearEvals();
        repaint();
        log.println(boardNum);
        log.println(Player.toString(turn)+" "+Position.toString(position));
        this.lastPlayed = boardNum;
        this.boardNum = position;
        this.turn = Player.other(turn);
    }
    
    public void game()
    {
        Board[] miniboards = ticTactics.miniboards();
        Point coords = new Point();
        while (ticTactics.finalEval(Player.X)==Eval.NOT_SET) {
            int newBoardNum, position;
            evaluate(turn,boardNum,lastPlayed);
            setTitle(title+" : Enter "+turnString(turn));
            do {
                while (getCaseClicked(coords)<0) 
                    ;
                newBoardNum = (coords.x/3) + (coords.y/3)*3;
                position = (coords.x%3) + (coords.y%3)*3;
            } while (! (miniboards[newBoardNum].player(position)==Player.EMPTY
                  && (newBoardNum==boardNum || miniboards[boardNum].isFull())));
            boardNum=newBoardNum;
            ticTactics.play(boardNum,position,turn);
            ticTactics.clearEvals();
            repaint();
            log.println(Player.toString(turn)+" "+Position.toString(position));
            turn = Player.other(turn);
            lastPlayed = boardNum;
            boardNum = position;
        }
        
        if (ticTactics.finalEval(Player.X)==Eval.WIN) setTitle(title+" : X has won");
        else if (ticTactics.finalEval(Player.O)==Eval.WIN) setTitle(title+" : O has won");
        else setTitle(title+" : DRAW game");
        
    }
    
    private int choosePosition(int level, int turn, int boardNum, int playedFrom)
    {
        ticTactics.clearEvals();
        setTitle(title+" : calculating "+turnString(turn)+" (level "+level+")...");
        ticTactics.limitedDepthMinimax(level,0,turn,boardNum,playedFrom,true,me);
        repaint();
        int[][] firstMoveEvals = ticTactics.firstMoveEvals();
        int max=Eval.NOT_SET;
        int choice=-1;
        for (int position=0; position<9; position++) {
            int eval = firstMoveEvals[boardNum][position];
            if (eval>max) { choice=position; max=eval; }
        }
        if (max!=Eval.NOT_SET) return boardNum*9+choice;
        int boardChosen = -1;
        for (int board=0; board<9; board++) {
            if (board==boardNum) continue;
            for (int position=0; position<9; position++) {
                int eval = firstMoveEvals[boardNum][position];
                if (eval>max) { choice=position; boardChosen=board; max=eval; }
            }
        }
        return boardChosen*9+choice;
    }

    private int nbCasesVides()
    {
        Board[] miniboards = ticTactics.miniboards();
        int nbCasesVides=0;
        for (int b=0; b<9; b++)
            for (int p=0; p<9; p++)
                if (miniboards[b].player(p)==Player.EMPTY)
                    nbCasesVides++;
        return nbCasesVides;
    }
    
    public void automaticGame()
    {
        Board[] miniboards = ticTactics.miniboards();
        int nbCasesVides=nbCasesVides();
        while (!ticTactics.isWonBy(Player.X) && !ticTactics.isWonBy(Player.O)) {
            int newBoardNum, position;
            int level = 600/nbCasesVides;
            int choice = choosePosition(level,turn,boardNum,lastPlayed);
            setTitle(title+" : Enter "+turnString(turn));
            lastPlayed = boardNum;
            boardNum = choice/9;
            position = choice%9;
            if (ticTactics.firstMoveEvals()[boardNum][position]==Eval.WIN) break;
            ticTactics.play(boardNum,position,turn);
            log.println(Player.toString(turn)+" "+Position.toString(position));
            nbCasesVides--;
            ticTactics.clearEvals();
            repaint();
            turn = Player.other(turn);
            boardNum = position;
        }
    }


    public static void main(String[] args) throws IOException
    {
        if (args.length!=2) {
            System.out.println("java IHM x/o opponent_name");
            System.exit(1);
        }
        int me = Character.toLowerCase(args[0].charAt(0))=='o' ? Player.O : Player.X;
        TicTactics ticTactics = new TicTactics();
        IHM ihm = new IHM(args[1], me, ticTactics);
        ihm.initGame();
        ihm.selectInitialBoard();
        ihm.game();
    }
        

}
