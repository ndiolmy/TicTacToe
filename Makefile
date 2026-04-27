CC = gcc
CFLAGS =  -W -Wall -O3

ttt: ulti_tictactoe.c
	gcc $(CFLAGS) -o ttt ulti_tictactoe.c

clean:
	rm -f ttt
