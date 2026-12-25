## Makefile para compilar el documento diseno-cambios-de-red.tex
## Requisitos: pdflatex, plantuml
##
## Uso:
##   make              → genera diagramas PNG y compila el PDF
##   make diagrams     → solo genera los PNGs de PlantUML
##   make pdf          → solo compila el PDF (requiere que existan los PNGs)
##   make clean        → borra archivos temporales de LaTeX
##   make cleanall     → borra también los PNGs generados

PLANTUML     ?= plantuml
PDFLATEX     ?= pdflatex

PUML_DIR  = img
PUML_FILES = $(wildcard $(PUML_DIR)/*.puml)
PNG_FILES  = $(patsubst $(PUML_DIR)/%.puml,$(PUML_DIR)/%.png,$(PUML_FILES))

.PHONY: all diagrams pdf clean cleanall

all: diagrams pdf

diagrams: $(PNG_FILES)

$(PUML_DIR)/%.png: $(PUML_DIR)/%.puml
	$(PLANTUML) -tpng -o $(abspath $(PUML_DIR)) $<

pdf: $(PNG_FILES) diseno-cambios-de-red.tex
	$(PDFLATEX) -interaction=nonstopmode diseno-cambios-de-red.tex
	$(PDFLATEX) -interaction=nonstopmode diseno-cambios-de-red.tex

clean:
	rm -f *.aux *.log *.toc *.out *.fls *.fdb_latexmk

cleanall: clean
	rm -f $(PNG_FILES) diseno-cambios-de-red.pdf
