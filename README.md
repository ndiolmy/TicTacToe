# Ultimate Tic-Tac-Toe AI (Alpha-Beta Pruning)

## Description

Ce projet implémente une version du jeu Ultimate Tic-Tac-Toe avec une intelligence artificielle basée sur l’algorithme Alpha-Beta Pruning.

L’IA joue contre un humain en utilisant une recherche minimax optimisée avec une profondeur contrôlée.

## Fonctionnalités

- Jeu Ultimate Tic-Tac-Toe (3x3 de grilles 3x3)
- IA avec alpha-beta pruning
- Profondeur max : MAXPROF = 6 (modifiable mais attention temps de calcul exponentiel!)
- Évaluation heuristique
- Détection victoire / match nul
- Interface console

## Architecture

- board.h / board.c : gestion du plateau
- rules.h / rules.c : règles du jeu
- eval.h / eval.c : fonction d’évaluation
- search.h / search.c : alpha-beta pruning
-main.c : programme principal
- tests.c : tests des règles de jeu

## Compilation

make

ou :

gcc -Wall -W -O3 -Iinclude -o ttt src/main.c src/board.c src/rules.c src/eval.c src/search.c

## Exécution

./ttt <color>

color:
- 1  -> IA joue blanc (donc commence)
- -1 -> IA joue noir (donc joue en 2e)
- 2  -> équivalent à -1

## Gameplay

Le joueur entre des coups sous forme :
coordonnées de 0 à 2 pour les grands et petits carrés, avec pour les deux comme origines le coin en haut à gauche
x_big_square y_big_square(choix du grand carré au premier coup ou cas de liberté) x_small_square y_small_square

L’IA calcule son meilleur coup via alpha-beta.

## Constantes

MAXPROF = 6 (modifiable)
SIZEX = 3
SIZEY = 3
WHITE = 1
BLACK = -1

## Fin de partie

- victoire détectée via win()
- match nul si toutes les cases sont pleines

## Auteur

Projet Ultimate Tic-Tac-Toe avec IA alpha-beta en C
