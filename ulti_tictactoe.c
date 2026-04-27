// Define timer to exit on fix time instead of fix prof 
//#define TIMER
#define MAXPROF 7

/* Compile with:
gcc -W -Wall -O3 p4_iter_hash_bmove.c
The program uses __attribute__((packed)) to reduce the global size
of hash tables. This might result in slower programs or even
in core dumps. Be Warned and Check!
 */
#define _GNU_SOURCE
#include <stdlib.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>
#include <string.h>
#include <sys/time.h>
#include <signal.h>
#include <stdbool.h>

#ifndef SIZEX
#define SIZEX 3
#endif
#ifndef SIZEY
#define SIZEY 3
#endif


#define EXIT_ERROR 126
#define MAXV INT16_MAX
#define WIN (MAXV-1)
#define BWIN (WIN-SIZEX*SIZEY*SIZEX*SIZEY)
#define GET_OUT 32768

#ifndef NB_BITS
#if (SIZEX<6)
#define NB_BITS 26
#elif (SIZEX==6)
#define NB_BITS 27
#else
#define NB_BITS 28
#endif
#endif

#define max(a,b) \
   ({ __typeof__ (a) _a = (a); \
       __typeof__ (b) _b = (b); \
     _a > _b ? _a : _b; })

#define min(a,b) \
   ({ __typeof__ (a) _a = (a); \
       __typeof__ (b) _b = (b); \
     _a < _b ? _a : _b; })


/*  handler function for signal 
 */

int get_out = false;
#ifdef TIMER
void handler(int __attribute__ ((unused)) signum) {get_out=true;};
#endif

long int uuid=0;

#define EMPTY 0
#define WHITE 1
#define BLACK -1



void print_board(int tab[SIZEX][SIZEY][SIZEX][SIZEY]) { //construction of the board which is an array(9x9) representing
  int count1 = 0;										//the 9 big squares(3x3) and each of them has 9 little squares(1x1)
  int count2 = 0;										//beware the indices start at 0!
  fprintf(stderr,"-------------\n");
  for (int x=0;x<9;x++){
    fprintf(stderr,"|");
    for (int y=0;y<9;y++) {
      int i = x/3, j = y/3, k = x%3, l = y%3;
      if (tab[i][j][k][l] == 0) fprintf(stderr,".");
      if (tab[i][j][k][l] == 1) fprintf(stderr,"X");
      if (tab[i][j][k][l] == -1) fprintf(stderr,"O");
      count1++;
      if (count1 == 3) {
        count1 = 0; 
        fprintf(stderr,"|");
      }  
    }
    fprintf(stderr,"\n");  
    count2++;
      if (count2 == 3) {
        count2 = 0; 
        fprintf(stderr,"-------------\n");
      }  
  }
}


int id_eval[9][3] = {												//array of the winning positions for a 3x3 square
  {0,1,2}, {0,3,6}, {2,5,8}, {6,7,8},{1,4,7},{3,4,5},{0,4,8},{2,4,6}
};

int eval(int big_sqr[SIZEX][SIZEY],int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {//evaluation function of a position which considers :
  int res=0, a=0;														 
  for (int x=0;x<SIZEX;x++) {
    for (int y=0;y<SIZEY;y++) {
      if (big_sqr[x][y]==1) res = res + 5 ;								 //the number of big squares won 
      if (big_sqr[x][y]==-1) res = res - 5;
    }
  }

  for (int i=0;i<9;i++) {
    for (int j=0;j<3;j++) {
      int kx = id_eval[i][j]/3, ky =  id_eval[i][j]%3;
      a = a + big_sqr[kx][ky];
    }
    if (a==2) res = res + 20;											 //if there are two big squares won in a winning positions
    if (a==-2) res = res - 20;
    a=0;
  }

  for (int ix=0;ix<3;ix++) {
   for (int jx=0;jx<3;jx++) {
     for (int k=0;k<9;k++) {
       for (int l=0;l<3;l++) {
         int kx = id_eval[k][l]/3, ky =  id_eval[k][l]%3;
         a = a + tab[ix][jx][kx][ky];
       }
       if (a==2) res = res + 2;											 //the numbers of little squares won on the board
       if (a==-2) res = res - 2;
       a=0;
     }
   }
  }

  if (big_sqr[1][1]==1) res = res + 7;									 //if the little square at the center of the board is won
  if (big_sqr[1][1]==-1) res = res - 7;

  

  return res;
}

void play(int xs,int ys,int xb,int yb,int color,//make a move on the board
	  int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
  tab[xb][yb][xs][ys]=color;
}
void unplay(int xs,int ys,int xb,int yb,		//unmake a move on the board
	  int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
  tab[xb][yb][xs][ys]=EMPTY;
}

int id_test[9][4][3]={						//array of winning combinations for the 9 squares 
    {{0,1,2},{0,3,6},{0,4,8},{-1,-1,-1}},
    {{0,1,2},{1,4,7},{-1,-1,-1},{-1,-1,-1}},
    {{0,1,2},{2,5,8},{2,4,6},{-1,-1,-1}},
    {{3,4,5},{0,3,6},{-1,-1,-1},{-1,-1,-1}},
    {{3,4,5},{1,4,7},{0,4,8},{2,4,6}},
    {{3,4,5},{2,5,8},{-1,-1,-1},{-1,-1,-1}},
    {{6,7,8},{0,3,6},{-1,-1,-1},{-1,-1,-1}},
    {{6,7,8},{1,4,7},{-1,-1,-1},{-1,-1,-1}},
    {{6,7,8},{2,5,8},{0,4,8},{-1,-1,-1}},
};

bool ttt(int sqr[SIZEX][SIZEY],int* wcolor, int x, int y)  {//function that returns true if the move(x,y) wins a square
    int c = 3*x + y;										//wcolor is the value of the winning color
    for (int i=0;i<4;i++) {
        int k0 = id_test[c][i][0];
        if (k0 == -1) return false;
        int k1 = id_test[c][i][1];
        int k2 = id_test[c][i][2];
        int x0 = k0/3, y0 = k0%3;
        int x1 = k1/3, y1 = k1%3;
        int x2 = k2/3, y2 = k2%3;
        if ((sqr[x0][y0] == sqr[x1][y1]) && (sqr[x0][y0] == sqr[x2][y2]) && (sqr[x0][y0] != 0)) {
          if (sqr[x0][y0] == 1) {
            *wcolor = 1 ;}
          else {
            *wcolor = -1;}
          return true;}
    }
    return false;
  }


bool win(int big_sqr[SIZEX][SIZEY], int* wcolor,int old_x,int old_y) {//not necessary but set a difference between winning a big square
  return ttt(big_sqr,wcolor,old_x,old_y);							  //and winning the board	
}

void complete(int big_sqr[SIZEX][SIZEY],int* wcolor,int old_x,int old_y) {//updates the big squares board when a move is played
      if (big_sqr[old_x][old_y] == 0)  {
        if (*wcolor == WHITE) big_sqr[old_x][old_y] = 1; else big_sqr[old_x][old_y] = -1;
      } 
}



bool full(int sqr[SIZEX][SIZEY]) { //tests if a square is full
  for (int xs=0;(xs<SIZEX);xs++) {
    for (int ys=0;(ys<SIZEY);ys++) {
      if (sqr[xs][ys]==0) return false;
    }
  }
  return true;
}

void copy(int src[SIZEX][SIZEY], int dst[SIZEX][SIZEY]) { //creates a copy of a board
  for (int x = 0; x <SIZEX; x++)
    for (int y=0; y < SIZEY; y++)
      dst[x][y] = src[x][y];
}

bool is_move_legal(int xs, int ys, int xb, int yb, int last_xs, int last_ys,         //tests if a move is legal
                   int big_sqr[SIZEX][SIZEY], int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
    int next_xb = last_xs; //because (xs,ys) forces to play in the big square (xb,yb), with (xb,yb)=(xs,ys)
    int next_yb = last_ys;


    if (big_sqr[next_xb][next_yb] != 0 || full(tab[next_xb][next_yb])) {//illegal move if the big square is already full or won
        return big_sqr[xb][yb] == 0 && !full(tab[xb][yb]) && tab[xb][yb][xs][ys] == 0;//legal move if the big square(xb,yb) is not full and not 
    }																				  //won and the little square(xs,ys) is not won

    
    return xb == next_xb && yb == next_yb && tab[xb][yb][xs][ys] == 0;//otherwise verifies that the move is played in the forced big square and 
}																	  //if it is possible 

    
int best_move;
int alpha_beta(int alpha, int beta, int color, int depth,//explores the game tree in order to find the best move; returns the evaluation
               int tab[SIZEX][SIZEY][SIZEX][SIZEY], int big_sqr[SIZEX][SIZEY],//of the position after exploration
               int forced_xb, int forced_yb,
               int maxdepth, int base)
{
    int a = alpha, b = beta;
    if (depth >= maxdepth) return eval(big_sqr, tab);//when depth reaches maxdepth, exploration endes

    int g = (color == WHITE) ? -MAXV : MAXV;//initializes g with the "smallest" value for the color
    int backup[SIZEX][SIZEY];
    copy(big_sqr, backup);

    for (int xb = 0; xb < SIZEX && a <= b; xb++) {
        for (int yb = 0; yb < SIZEY && a <= b; yb++) {
            for (int xs = 0; xs < SIZEX && a <= b; xs++) {
                for (int ys = 0; ys < SIZEY && a <= b; ys++) {
                    
                    if (!is_move_legal(xs, ys, xb, yb, forced_xb, forced_yb, big_sqr, tab))
                        continue;

                    play(xs, ys, xb, yb, color, tab);

                    int wcolor;
                    if (ttt(tab[xb][yb], &wcolor, xs, ys)) {//checks if the move wins
                        complete(big_sqr, &wcolor, xb, yb);//beware that tab[xb][yb] is not equal to big_sqr here!
                        if (win(big_sqr, &wcolor, xb, yb)) {
                            unplay(xs, ys, xb, yb, tab);
                            copy(backup, big_sqr);
                            best_move = xs + ys * 3 + xb * 9 + yb * 27;//coding of the best move
                            return (color == WHITE) ? WIN - depth : -WIN + depth;//to choose the fastest win
                        }
                    }

                    int v = alpha_beta(a, b, -color, depth + 1, tab, big_sqr,//iteration for the next color
                                       xs, ys, maxdepth, base);

                    unplay(xs, ys, xb, yb, tab);
                    copy(backup, big_sqr);
                    if (get_out) return GET_OUT;//if time is out

                    if (color == WHITE) {
                        if (v > g) {//to memorize the move for the best score possible
                            if (depth == base) best_move = xs + ys * 3 + xb * 9 + yb * 27;
                        }
                        g = max(g, v);
                        a = max(a, g);//updates the guarantee for WHITE 
                    } else {
                        if (v < g) {
                            if (depth == base) best_move = xs + ys * 3 + xb * 9 + yb * 27;
                        }
                        g = min(g, v);
                        b = min(b, g);
                    }
                }
            }
        }
    }

    return g;
}

void decode_move(int move, int *xs, int *ys, int *xb, int *yb) {
    *xs = move % 3;
    *ys = (move / 3) % 3;
    *xb = (move / 9) % 3;
    *yb = (move / 27) % 3;
}

int main(int argc,char **argv)
{
  //initialization
  int tab[SIZEX][SIZEY][SIZEX][SIZEY];
  int big_sqr[SIZEX][SIZEY];

  for (int i=0;i<SIZEX;i++) {
    for (int j=0;j<SIZEY;j++) {
      for (int k=0;k<SIZEX;k++) {
        for (int l=0;l<SIZEY;l++) {
          tab[i][j][k][l] = 0;
        }
      }									
      big_sqr[i][j] = 0;
    }
  }
  
  int maxdepth,base,old_best_move;
  int move_xs=0,move_ys=0;
  int xs = 1, ys = 1, xb, yb;
  int wcolor;
  int ret;
  int count = 0;
  clock_t time,otime;
  double ftime;
 
  int player=-1;

#ifdef TIMER
  if (argc!=3) {
    fprintf(stderr,"usage: a.out <color> <time_by_move>\n");
    exit(-1);
  }
#else
  if (argc<2) {
    fprintf(stderr,"usage: a.out <color>\n");
    exit(-1);
  }
#endif
  player = atoi(argv[1]);
  if (player==2) player=-1;
  if ((player!=WHITE)&&(player!=BLACK)) {
    fprintf(stderr,"Color must be -1 or 1 and is %d\n",player);
    exit(-1);
  }
#ifdef TIMER//set the timer
  double limit_time,timef,timei;
  limit_time=atof(argv[2]);
  struct sigaction sa;
  struct itimerval timer;
  if ((limit_time<1.)||(limit_time>60.0)) {
    fprintf(stderr,"Time must be >=1 and <=60 seconds\n");
    exit(-1);
  }

  timei=(int)limit_time;
  timef=limit_time-timei;
  fprintf(stderr,"timef=%f timei=%f\n",timef,timei);

  bzero(&timer,sizeof(timer));
  bzero(&sa,sizeof(sa));
  sa.sa_handler=handler;
  ret=sigaction(SIGALRM,&sa,NULL);
  if (ret!=0) {
    perror("sigaction:");
    exit(-1);
  }
#endif



  
  base=0;
  while (true) {
    if (player==1) {
      maxdepth=base;
      otime=clock();
      old_best_move=-1;
      /* Arm timer */
#ifdef TIMER
      timer.it_value.tv_sec=(time_t)timei;
      timer.it_value.tv_usec=(suseconds_t)(1000000.0*timef);
      // Activate timer at your own risks
      // In debug mode it is sometimes a nuisance
      // Sometimes it is easier to set a limit to depth for exiting
      ret=setitimer(ITIMER_REAL,&timer,NULL);
      if (ret!=0) {
	perror("setitimer:");
	exit(-1);
      }
#endif //robot's move
      do {//runs the alphabeta to get the best move
        maxdepth++;
        best_move=-1;
        get_out=false;
        fprintf(stderr,"Starting with base=%d maxdepth=%d\n",
              base,maxdepth);
        ret=alpha_beta(-MAXV,MAXV,WHITE,base,tab,big_sqr,xs,ys,maxdepth,base);
        time=clock()-otime;
        ftime=(double)time/(double)CLOCKS_PER_SEC;
        fprintf(stderr,"best_move=%d ret=%d base=%d maxdepth=%d time=%f\n",
              best_move,ret,base,maxdepth,ftime);
        if (ret==GET_OUT) best_move=old_best_move; else old_best_move=best_move;
        if (best_move==-1) {fprintf(stderr,"error best_move\n");exit(EXIT_ERROR);}
      }
#ifndef TIMER
      while (((maxdepth-base)<MAXPROF)&&
	     (maxdepth<(SIZEX*SIZEY*SIZEX*SIZEY-1))&&
	     (ret<BWIN));
#else
      while ((!get_out)&&(ret<BWIN));
      /* Disarm timer */
      timer.it_value.tv_sec=0;
      timer.it_value.tv_usec=0;
      setitimer(ITIMER_REAL,&timer,NULL);
#endif
      //plays the move
      decode_move(best_move,&xs,&ys,&xb,&yb);
      
      tab[xb][yb][xs][ys] = WHITE;
      if (ttt(tab[xb][yb],&wcolor,xs,ys)) {
          complete(big_sqr,&wcolor,xb,yb);
      }  
      //hv^=hashesw[best_move][first[best_move]];
      fprintf(stderr,"[");
          for (int i=0;i<SIZEX;i++){//prints the big squares
            fprintf(stderr,"[");
            for (int j=0;j<SIZEY;j++) {
              fprintf(stderr,"%d, ",big_sqr[i][j]);
            }
            fprintf(stderr,"], ");
          }
      fprintf(stderr,"]\n");
      fprintf(stderr,"My move:%d %d(big square), %d %d(small square)\n",xb,yb,xs,ys);
      print_board(tab);
      //printf("%d\n", yb*1000+(2-xb)*100+ys*10+(2-xs));
      fflush(stdout);
      base++;//updates the number of played moves
      if (win(big_sqr,&wcolor,xb,yb)) {fprintf(stderr,"The game is over : you lost !\n") ; break;}
      bool draw = true;//to verify if there is a draw
      for (int i=0;i<SIZEX;i++){
        for(int j=0;j<SIZEY;j++){
            if(!full(tab[i][j])) {draw = false;break;}
        }
        if (!draw) break;
      }
      if(draw) {printf("The game is a draw\n");break;}
    }
    player=1;
    //human's move
    while (true) {
        if ((xs==1) && (ys==1) && (count<1)) {//to get the first move
        fprintf(stderr,"Your first move : ");
      
        scanf("%d %d",&xs,&ys);
        
      }
      count++;
      
       
      fprintf(stderr,"Your move : ");
       
      scanf("%d %d",&move_xs,&move_ys);
      tab[xs][ys][move_xs][move_ys]= BLACK;
        
      if (ttt(tab[xs][ys],&wcolor,move_xs,move_ys)) {
          complete(big_sqr,&wcolor,xs,ys);
      }  
      fprintf(stderr,"[");
      for (int i=0;i<SIZEX;i++){
        fprintf(stderr,"[");
        for (int j=0;j<SIZEY;j++) {
          fprintf(stderr,"%d, ",big_sqr[i][j]);
        }
        fprintf(stderr,"], ");
      }
      fprintf(stderr,"]\n");
	      // hv^=hashesb[move][first[move]];
	      base++;
	      break;
    }
    
    print_board(tab);
    if (win(big_sqr,&wcolor,xs,ys)) {fprintf(stderr,"The game is over : you won !\n"); break;}
    bool draw = true;
    for (int i=0;i<SIZEX;i++){
      for(int j=0;j<SIZEY;j++){
        if(!full(tab[i][j])) {draw = false;break;}
      }
     if (!draw) break;
    }
    if(draw) {printf("The game is a draw\n");break;}
    xs = move_xs;
    ys = move_ys;
  }
  exit(0);
}

