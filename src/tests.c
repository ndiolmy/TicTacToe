#include <stdio.h>
#include <stdbool.h>
#include <string.h>
#include "board.h"
#include "rules.h"
#include "eval.h"
#include "search.h"

#define SIZEX 3
#define SIZEY 3
#define EMPTY 0
#define WHITE 1
#define BLACK -1

int tests_passed =0;
int tests_failed= 0;

#define TEST(name, cond) \
	do {\
		if (cond){\
			printf("OK %s\n",name);\
			tests_passed++;}\
		else {\
			printf("FAIL %s\n", name);\
			tests_failed++;}\
	}while(0)
	
	

void init_tab(int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
    for (int i=0;i<SIZEX;i++)
        for (int j=0;j<SIZEY;j++)
            for (int k=0;k<SIZEX;k++)
                for (int l=0;l<SIZEY;l++)
                    tab[i][j][k][l] = EMPTY;
}

void init_sqr(int sqr[SIZEX][SIZEY]) {
    for (int i=0;i<SIZEX;i++)
        for (int j=0;j<SIZEY;j++)
            sqr[i][j] = EMPTY;
}

// =====================
// TESTS TTT (victoire petite case)
// =====================

void test_ttt() {
    int sqr[SIZEX][SIZEY];
    int wcolor;

    // Victoire horizontale ligne 0
    init_sqr(sqr);
    sqr[0][0] = WHITE; sqr[0][1] = WHITE; sqr[0][2] = WHITE;
    TEST("ttt: victoire horizontale ligne 0 WHITE",
        ttt(sqr, &wcolor, 0, 2) == true && wcolor == WHITE);

    // Victoire horizontale ligne 1
    init_sqr(sqr);
    sqr[1][0] = BLACK; sqr[1][1] = BLACK; sqr[1][2] = BLACK;
    TEST("ttt: victoire horizontale ligne 1 BLACK",
        ttt(sqr, &wcolor, 1, 2) == true && wcolor == BLACK);

    // Victoire horizontale ligne 2
    init_sqr(sqr);
    sqr[2][0] = WHITE; sqr[2][1] = WHITE; sqr[2][2] = WHITE;
    TEST("ttt: victoire horizontale ligne 2 WHITE",
        ttt(sqr, &wcolor, 2, 0) == true && wcolor == WHITE);

    // Victoire verticale colonne 0
    init_sqr(sqr);
    sqr[0][0] = WHITE; sqr[1][0] = WHITE; sqr[2][0] = WHITE;
    TEST("ttt: victoire verticale colonne 0 WHITE",
        ttt(sqr, &wcolor, 2, 0) == true && wcolor == WHITE);

    // Victoire verticale colonne 1
    init_sqr(sqr);
    sqr[0][1] = BLACK; sqr[1][1] = BLACK; sqr[2][1] = BLACK;
    TEST("ttt: victoire verticale colonne 1 BLACK",
        ttt(sqr, &wcolor, 0, 1) == true && wcolor == BLACK);

    // Victoire verticale colonne 2
    init_sqr(sqr);
    sqr[0][2] = WHITE; sqr[1][2] = WHITE; sqr[2][2] = WHITE;
    TEST("ttt: victoire verticale colonne 2 WHITE",
        ttt(sqr, &wcolor, 1, 2) == true && wcolor == WHITE);

    // Victoire diagonale principale
    init_sqr(sqr);
    sqr[0][0] = WHITE; sqr[1][1] = WHITE; sqr[2][2] = WHITE;
    TEST("ttt: victoire diagonale principale WHITE",
        ttt(sqr, &wcolor, 2, 2) == true && wcolor == WHITE);

    // Victoire diagonale anti-diagonale
    init_sqr(sqr);
    sqr[0][2] = BLACK; sqr[1][1] = BLACK; sqr[2][0] = BLACK;
    TEST("ttt: victoire anti-diagonale BLACK",
        ttt(sqr, &wcolor, 0, 2) == true && wcolor == BLACK);

    // Pas de victoire
    init_sqr(sqr);
    sqr[0][0] = WHITE; sqr[0][1] = BLACK; sqr[0][2] = WHITE;
    TEST("ttt: pas de victoire",
        ttt(sqr, &wcolor, 0, 2) == false);

    // Case vide ne gagne pas
    init_sqr(sqr);
    TEST("ttt: case vide ne gagne pas",
        ttt(sqr, &wcolor, 1, 1) == false);
}

// =====================
// TESTS FULL
// =====================

void test_full() {
    int sqr[SIZEX][SIZEY];

    // Case pleine
    for (int i=0;i<SIZEX;i++)
        for (int j=0;j<SIZEY;j++)
            sqr[i][j] = WHITE;
    TEST("full: case pleine", full(sqr) == true);

    // Case vide
    init_sqr(sqr);
    TEST("full: case vide", full(sqr) == false);

    // Case presque pleine
    for (int i=0;i<SIZEX;i++)
        for (int j=0;j<SIZEY;j++)
            sqr[i][j] = WHITE;
    sqr[2][2] = EMPTY;
    TEST("full: une case vide restante", full(sqr) == false);
}

// =====================
// TESTS IS_MOVE_LEGAL
// =====================

void test_is_move_legal() {
    int tab[SIZEX][SIZEY][SIZEX][SIZEY];
    int big_sqr[SIZEX][SIZEY];
    init_tab(tab);
    init_sqr(big_sqr);

    // Coup légal dans la case forcée
    TEST("legal: coup dans la case forcée",
        is_move_legal(0, 0, 1, 1, 1, 1, big_sqr, tab) == true);

    // Coup illégal hors de la case forcée
    TEST("legal: coup hors case forcée interdit",
        is_move_legal(0, 0, 0, 0, 1, 1, big_sqr, tab) == false);

    // Case déjà jouée interdite
    tab[1][1][0][0] = WHITE;
    TEST("legal: case déjà jouée interdite",
        is_move_legal(0, 0, 1, 1, 1, 1, big_sqr, tab) == false);

    // Liberté si grande case gagnée
    init_tab(tab);
    big_sqr[1][1] = WHITE;
    TEST("legal: liberté si grande case gagnée",
        is_move_legal(0, 0, 0, 0, 1, 1, big_sqr, tab) == true);

    // Liberté si grande case pleine
    init_sqr(big_sqr);
    for (int i=0;i<SIZEX;i++)
        for (int j=0;j<SIZEY;j++)
            tab[1][1][i][j] = WHITE;
    TEST("legal: liberté si grande case pleine",
        is_move_legal(0, 0, 0, 0, 1, 1, big_sqr, tab) == true);

    // Interdit de jouer dans une grande case gagnée même en liberté
    init_tab(tab);
    init_sqr(big_sqr);
    big_sqr[1][1] = WHITE;  // case forcée gagnée
    big_sqr[0][0] = WHITE;  // case cible aussi gagnée
    TEST("legal: interdit de jouer dans grande case gagnée",
        is_move_legal(0, 0, 0, 0, 1, 1, big_sqr, tab) == false);
}

// =====================
// TESTS COMPLETE
// =====================

void test_complete() {
    int big_sqr[SIZEX][SIZEY];
    int wcolor;

    // Complete met à jour big_sqr pour WHITE
    init_sqr(big_sqr);
    wcolor = WHITE;
    complete(big_sqr, &wcolor, 1, 1);
    TEST("complete: big_sqr mis à jour pour WHITE",
        big_sqr[1][1] == 1);

    // Complete met à jour big_sqr pour BLACK
    init_sqr(big_sqr);
    wcolor = BLACK;
    complete(big_sqr, &wcolor, 0, 0);
    TEST("complete: big_sqr mis à jour pour BLACK",
        big_sqr[0][0] == -1);

    // Complete ne modifie pas une case déjà gagnée
    init_sqr(big_sqr);
    big_sqr[1][1] = WHITE;
    wcolor = BLACK;
    complete(big_sqr, &wcolor, 1, 1);
    TEST("complete: ne modifie pas une case déjà gagnée",
        big_sqr[1][1] == WHITE);
}

// =====================
// TESTS WIN (victoire globale)
// =====================

void test_win() {
    int big_sqr[SIZEX][SIZEY];
    int wcolor;

    // Victoire globale horizontale
    init_sqr(big_sqr);
    big_sqr[0][0] = WHITE; big_sqr[0][1] = WHITE; big_sqr[0][2] = WHITE;
    TEST("win: victoire globale horizontale WHITE",
        win(big_sqr, &wcolor, 0, 2) == true && wcolor == WHITE);

    // Victoire globale verticale
    init_sqr(big_sqr);
    big_sqr[0][1] = BLACK; big_sqr[1][1] = BLACK; big_sqr[2][1] = BLACK;
    TEST("win: victoire globale verticale BLACK",
        win(big_sqr, &wcolor, 2, 1) == true && wcolor == BLACK);

    // Victoire globale diagonale
    init_sqr(big_sqr);
    big_sqr[0][0] = WHITE; big_sqr[1][1] = WHITE; big_sqr[2][2] = WHITE;
    TEST("win: victoire globale diagonale WHITE",
        win(big_sqr, &wcolor, 2, 2) == true && wcolor == WHITE);

    // Pas de victoire globale
    init_sqr(big_sqr);
    big_sqr[0][0] = WHITE; big_sqr[1][1] = BLACK;
    TEST("win: pas de victoire globale",
        win(big_sqr, &wcolor, 0, 0) == false);
}

// =====================
// TESTS PLAY / UNPLAY
// =====================

void test_play_unplay() {
    int tab[SIZEX][SIZEY][SIZEX][SIZEY];
    init_tab(tab);

    play(1, 1, 0, 0, WHITE, tab);
    TEST("play: case bien mise à jour",
        tab[0][0][1][1] == WHITE);

    unplay(1, 1, 0, 0, tab);
    TEST("unplay: case bien remise à vide",
        tab[0][0][1][1] == EMPTY);
}

// =====================
// MAIN
// =====================

int main() {
    printf("\n=== TESTS UNITAIRES ===\n\n");

    printf("--- ttt ---\n");
    test_ttt();

    printf("\n--- full ---\n");
    test_full();

    printf("\n--- is_move_legal ---\n");
    test_is_move_legal();

    printf("\n--- complete ---\n");
    test_complete();

    printf("\n--- win ---\n");
    test_win();

    printf("\n--- play/unplay ---\n");
    test_play_unplay();

    printf("\n=== RÉSULTAT : %d/%d tests passés ===\n",
        tests_passed, tests_passed + tests_failed);

    return tests_failed > 0 ? 1 : 0;
}
