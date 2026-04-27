#define MAXPROF 6

#define _GNU_SOURCE
#include <stdlib.h>
#include <stdio.h>
#include <stdbool.h>
#include "board.h"
#include "rules.h"
#include "eval.h"
#include "search.h"

#ifndef SIZEX
#define SIZEX 3
#endif
#ifndef SIZEY
#define SIZEY 3
#endif

#define MAXV INT16_MAX
#define WIN (MAXV-1)
#define BWIN (WIN-SIZEX*SIZEY*SIZEX*SIZEY)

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

#define EMPTY 0
#define WHITE 1
#define BLACK -1

int id_eval[9][3] = {												//array of the winning positions for a 3x3 square
  {0,1,2}, {0,3,6}, {2,5,8}, {6,7,8},{1,4,7},{3,4,5},{0,4,8},{2,4,6}
};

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
  
  if (argc<2) {
    fprintf(stderr,"usage: a.out <color>\n");
    exit(-1);
  }

  player = atoi(argv[1]);
  if (player==2) player=-1;
  if ((player!=WHITE)&&(player!=BLACK)) {
    fprintf(stderr,"Color must be -1 or 1 and is %d\n",player);
    exit(-1);
  }
 
 base=0;
  while (true) {
    if (player==1) {
      maxdepth=base;
      otime=clock();
      old_best_move=-1;
      
      //robot's move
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
      
      //plays the move
      decode_move(best_move,&xs,&ys,&xb,&yb);
      
      tab[xb][yb][xs][ys] = WHITE;
      if (ttt(tab[xb][yb],&wcolor,xs,ys)) {
          complete(big_sqr,&wcolor,xb,yb);
      }  
      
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

