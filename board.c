#include "board.h"
#include <stdio.h>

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

void play(int xs,int ys,int xb,int yb,int color,//make a move on the board
	  int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
  tab[xb][yb][xs][ys]=color;
}

void unplay(int xs,int ys,int xb,int yb,		//unmake a move on the board
	  int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
  tab[xb][yb][xs][ys]=EMPTY;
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
  
