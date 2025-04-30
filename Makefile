all: graphuttt.out randuttt.out

graphlib = $(shell ocamlfind query graphics)

randuttt.out: randuttt.c
	gcc -o randuttt.out randuttt.c

graphuttt.out: graphuttt.ml
	ocamlopt -w -8 -I $(graphlib)  graphics.cmxa unix.cmxa graphuttt.ml -o graphuttt.out

clean:
	rm -f *.out *.o *.cmi *.cmx *~ log* *.s
