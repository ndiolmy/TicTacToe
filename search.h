#ifndef SEARCH_H
#define SEARCH_H

#ifndef SIZEX
#define SIZEX 3
#endif
#ifndef SIZEY
#define SIZEY 3
#endif

#define EMPTY 0
#define WHITE 1
#define BLACK -1

int alpha_beta(int alpha, int beta, int color, int depth, int tab[SIZEX][SIZEY][SIZEX][SIZEY], int big_sqr[SIZEX][SIZEY],
int forced_xb, int forced_yb,
               int maxdepth, int base,int* best_move);
#endif
