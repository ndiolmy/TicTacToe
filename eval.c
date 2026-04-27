#include "eval.h"
#include <stdio.h>
#include "rules.h"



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

  if (big_sqr[1][1]==1) res = res + 7;									 //if little squares in the big square of the center are won
  if (big_sqr[1][1]==-1) res = res - 7;

  

  return res;
}
