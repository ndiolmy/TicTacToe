#include "rules.h"
#include <stdio.h>
#include "board.h"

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





bool is_move_legal(int xs, int ys, int xb, int yb, int last_xs, int last_ys,         //tests if a move is legal
                   int big_sqr[SIZEX][SIZEY], int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
    int next_xb = last_xs; //because (xs,ys) forces to play in the big square (xb,yb), with (xb,yb)=(xs,ys)
    int next_yb = last_ys;


    if (big_sqr[next_xb][next_yb] != 0 || full(tab[next_xb][next_yb])) {//illegal move if the big square is already full or won
        return big_sqr[xb][yb] == 0 && !full(tab[xb][yb]) && tab[xb][yb][xs][ys] == 0;//legal move if the big square(xb,yb) is not full and not 
    }																				  //won and the little square(xs,ys) is not won

    
    return xb == next_xb && yb == next_yb && tab[xb][yb][xs][ys] == 0;//otherwise verifies that the move is played in the forced big square and 
}																	  //if it is possible 
