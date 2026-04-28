#include "search.h"
#include <stdio.h>
#include "eval.h"
#include "board.h"
#include "rules.h"
#include <stdint.h>

#define MAXV INT16_MAX
#define WIN (MAXV-1)
#define BWIN (WIN-SIZEX*SIZEY*SIZEX*SIZEY)

#define max(a,b) \
   ({ __typeof__ (a) _a = (a); \
       __typeof__ (b) _b = (b); \
     _a > _b ? _a : _b; })

#define min(a,b) \
   ({ __typeof__ (a) _a = (a); \
       __typeof__ (b) _b = (b); \
     _a < _b ? _a : _b; })



int alpha_beta(int alpha, int beta, int color, int depth,//explores the game tree in order to find the best move; returns the evaluation
               int tab[SIZEX][SIZEY][SIZEX][SIZEY], int big_sqr[SIZEX][SIZEY],//of the position after exploration
               int forced_xb, int forced_yb,
               int maxdepth, int base,int* best_move)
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
                            *best_move = xs + ys * 3 + xb * 9 + yb * 27;//coding of the best move
                            return (color == WHITE) ? WIN - depth : -WIN + depth;//to choose the fastest win
                        }
                    }

                    int v = alpha_beta(a, b, -color, depth + 1, tab, big_sqr,//iteration for the next color
                                       xs, ys, maxdepth, base, best_move);

                    unplay(xs, ys, xb, yb, tab);
                    copy(backup, big_sqr);
                    

                    if (color == WHITE) {
                        if (v > g) {//to memorize the move for the best score possible
                            if (depth == base) *best_move = xs + ys * 3 + xb * 9 + yb * 27;
                        }
                        g = max(g, v);
                        a = max(a, g);//updates the guarantee for WHITE 
                    } else {
                        if (v < g) {
                            if (depth == base) *best_move = xs + ys * 3 + xb * 9 + yb * 27;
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
