#ifndef RULES_H
#define RULES_H

#ifndef SIZEX
#define SIZEX 3
#endif
#ifndef SIZEY
#define SIZEY 3
#endif

#define EMPTY 0
#define WHITE 1
#define BLACK -1

extern int id_eval[9][3];

bool ttt(int sqr[SIZEX][SIZEY],int* wcolor, int x, int y);

bool win(int big_sqr[SIZEX][SIZEY], int* wcolor,int old_x,int old_y);

void complete(int big_sqr[SIZEX][SIZEY],int* wcolor,int old_x,int old_y);

bool is_move_legal(int xs, int ys, int xb, int yb, int last_xs, int last_ys, int big_sqr[SIZEX][SIZEY], int tab[SIZEX][SIZEY][SIZEX][SIZEY]);

#endif
