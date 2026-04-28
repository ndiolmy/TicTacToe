# Ultimate Tic-Tac-Toe AI (Alpha-Beta Pruning)

## Description

This project implements a version of the Ultimate Tic-Tac-Toe game with an artificial intelligence based on the Alpha-Beta Pruning algorithm.

The AI plays against a human using an optimized minimax search with controlled depth.

## 🎯 Ultimate Tic-Tac-Toe Rules

Ultimate Tic-Tac-Toe is played on a **3x3 grid of Tic-Tac-Toe boards**.
<img width="148" height="256" alt="image" src="https://github.com/user-attachments/assets/da1ba82c-e1f9-4440-96b8-b5af0ec299f7" />



### 🎮 How to Play

1. The first player can play in **any big square**, at any position.
2. The position played inside a small board determines the **next big square** where the opponent must play.

👉 Example:
- If a player plays in position `(1,2)` inside a small board  
- The opponent must play in the big square `(1,2)`


### 🚫 Special Rule (Freedom Move)

If the required big square is:
- already **won**
- or completely **full**

👉 Then the player can play in **any other available big square**

### 🏆 Winning the Game

- Winning a small board gives control of the corresponding big square
- To win the game, a player must align **3 big squares** (like classic Tic-Tac-Toe)


### ⚖️ Draw

- The game is a draw if all boards are filled without a global winner


## Features

- Ultimate Tic-Tac-Toe game (3x3 grid of 3x3 boards)
- AI using alpha-beta pruning
- Maximum search depth: MAXPROF = 6 (modifiable, but beware of exponential computation time!)
- Heuristic evaluation function
- Win / draw detection
- Console-based interface

## Architecture

- board.h / board.c: board management
- rules.h / rules.c: game rules
- eval.h / eval.c: evaluation function
- search.h / search.c: alpha-beta pruning
- main.c: main program
- tests.c: game rule tests

## Compilation

make

or:

gcc -Wall -W -O3 -Iinclude -o ttt src/main.c src/board.c src/rules.c src/eval.c src/search.c

## Execution

./ttt <color>

color:
- 1  -> AI plays white (starts first)
- -1 -> AI plays black (plays second)
- 2  -> equivalent to -1

## Gameplay

The player enters moves as follows:
coordinates from 0 to 2 for both big and small squares, with the origin at the top-left corner.

x_big_square y_big_square (choice of big square on first move or when free)  
x_small_square y_small_square

Example:  
0 0 1 1 → play in the center of the top-left big square  
1 1 → play in the center of the forced big square (when applicable)

The AI computes its best move using alpha-beta pruning.

## Constants

MAXPROF = 6 (modifiable)  
SIZEX = 3  
SIZEY = 3  
WHITE = 1  
BLACK = -1  

## End of Game

- victory detected via `win()`
- draw when all squares are filled

## ⚠️ Limitations & Improvements

Some features could not be implemented or still need improvement:

### ⏱️ Timer
- A time limit system for AI moves was planned
- Not implemented due to reliance on Linux-specific functions (e.g., signals, alarms)
- Portability issues on Windows (MSYS2 / MinGW)

### Game Rules (Player Side)
- Some game rules are not fully enforced yet
- The player can still perform certain illegal moves

## Author

Ultimate Tic-Tac-Toe AI project in C
