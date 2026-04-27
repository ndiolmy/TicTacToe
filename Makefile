CC = gcc
CFLAGS =  -W -Wall -O3
SRCS = main.c rules.c eval.c search.c board.c

ttt: $(SRCS)
	$(CC) $(CFLAGS) -o ttt $(SRCS)

clean:
	rm -f ttt
