CC = gcc
CFLAGS =  -W -Wall -O3 -Iinclude
SRCS = src/main.c src/rules.c src/eval.c src/search.c src/board.c
TESTS_SRCS = src/tests.c src/rules.c src/eval.c src/search.c src/board.c

ttt: $(SRCS)
	$(CC) $(CFLAGS) -o ttt $(SRCS)
	
tests : $(TESTS_SRCS)
	$(CC) $(CFLAGS) -o tests $(TESTS_SRCS)

clean:
	rm -f ttt
	rm -f tests
