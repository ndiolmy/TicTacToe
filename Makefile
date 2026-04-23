CC = gcc
CFLAGS =  -W -Wall -O3

mon_programme: ulti_tictactoe.c
	gcc $(CFLAGS) -o mon_programme ulti_tictacoe.c

clean:
	rm -f mon_programme
