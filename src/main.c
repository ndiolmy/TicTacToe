#define MAXPROF 6

#define _GNU_SOURCE
#include <stdlib.h>
#include <stdio.h>
#include <stdbool.h>
#include "board.h"
#include "rules.h"
#include "eval.h"
#include "search.h"
#include <time.h>
#include <stdint.h>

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



#define EMPTY 0
#define WHITE 1
#define BLACK -1



void decode_move(int move, int *xs, int *ys, int *xb, int *yb) {
    *xs = move % 3;
    *ys = (move / 3) % 3;
    *xb = (move / 9) % 3;
    *yb = (move / 27) % 3;
}

void read_move_ssq(int* xs,int* ys) {
	while (1) {
				printf("Enter move for small square (x y between 0 and 2): ");

				char buffer[100];
				fgets(buffer, sizeof(buffer),stdin);
				int extra=0;
				
				if (sscanf(buffer,"%d %d %n",xs,ys,&extra) != 2) {
					fprintf(stderr, "Error: you must enter 2 integers\n");
					continue;
				}
				
				if (buffer[extra]!='\0' && buffer[extra]!='\n') {
					fprintf(stderr, "Error: too many inputs\n");
					continue;
				}

				if (*xs < 0 || *xs > 2 || *ys < 0 || *ys > 2) {
					fprintf(stderr, "Error: values must be between 0 and 2\n");
					continue;
				}

			break;
	}		
}

void read_move_bsq(int* xs,int* ys) {
	while (1) {
				printf("Enter move for big square (x y between 0 and 2): ");

				char buffer[100];
				fgets(buffer, sizeof(buffer),stdin);
				int extra=0;
				
				if (sscanf(buffer,"%d %d %n",xs,ys,&extra) != 2) {
					fprintf(stderr, "Error: you must enter 2 integers\n");
					continue;
				}
				
				if (buffer[extra]!='\0' && buffer[extra]!='\n') {
					fprintf(stderr, "Error: too many inputs\n");
					continue;
				}

				if (*xs < 0 || *xs > 2 || *ys < 0 || *ys > 2) {
					fprintf(stderr, "Error: values must be between 0 and 2\n");
					continue;
				}

			break;
	}		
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
  
  int maxdepth,base, best_move;
  int move_xs=0,move_ys=0;
  int xs = 1, ys = 1, xb, yb;
  int wcolor;
  int ret;
  int free_move=0;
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
      
      
      //robot's move
      do {//runs the alphabeta to get the best move
        maxdepth++;
		best_move=-1;
        fprintf(stderr,"Starting with base=%d maxdepth=%d\n",
              base,maxdepth);
        ret=alpha_beta(-MAXV,MAXV,WHITE,base,tab,big_sqr,xs,ys,maxdepth,base,&best_move);
        time=clock()-otime;
        ftime=(double)time/(double)CLOCKS_PER_SEC;
        fprintf(stderr,"best_move=%d ret=%d base=%d maxdepth=%d time=%f\n",
              best_move,ret,base,maxdepth,ftime);
        if (best_move==-1) {fprintf(stderr,"error best_move\n");exit(EXIT_FAILURE);}
      }while (((maxdepth-base)<MAXPROF)&&(maxdepth<(SIZEX*SIZEY*SIZEX*SIZEY-1))&&(ret<BWIN));
      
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
			read_move_bsq(&xs,&ys);
    }
        
      
      count++;
      
      if((big_sqr[xs][ys]!=0) || (full(tab[xs][ys]))) {
		  printf("forced big square is won or full ! Choose your big square");
		  read_move_bsq(&xs,&ys);
		  read_move_ssq(&move_xs,&move_ys);break;
		  
		  
	   }
        
      if(free_move==0) { 
		  read_move_ssq(&move_xs,&move_ys);
		  tab[xs][ys][move_xs][move_ys]= BLACK;break;
	  }
      free_move = 0;
      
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

