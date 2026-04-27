#ifndef EVAL_H
#define EVAL_H

#ifndef SIZEX
#define SIZEX 3
#endif
#ifndef SIZEY
#define SIZEY 3
#endif

#define EMPTY 0
#define WHITE 1
#define BLACK -1

int eval(int big_sqr[SIZEX][SIZEY],int tab[SIZEX][SIZEY][SIZEX][SIZEY]);

#endif
