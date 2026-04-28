#ifndef BOARD_H
#define BOARD_H

#ifndef SIZEX
#define SIZEX 3
#endif
#ifndef SIZEY
#define SIZEY 3
#endif

#define EMPTY 0
#define WHITE 1
#define BLACK -1


void print_board(int tab[SIZEX][SIZEY][SIZEX][SIZEY]);

void play(int xs,int ys,int xb,int yb,int color,int tab[SIZEX][SIZEY][SIZEX][SIZEY]);

void unplay(int xs,int ys,int xb,int yb,int tab[SIZEX][SIZEY][SIZEX][SIZEY]);

bool full(int sqr[SIZEX][SIZEY]);

void copy(int src[SIZEX][SIZEY], int dst[SIZEX][SIZEY]);

#endif
