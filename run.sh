#!/bin/sh
# Compiles and starts GeneScope. Run it from the GeneScope folder: sh run.sh
mkdir -p out
javac -d out src/genescope/GeneScope.java && java -cp out genescope.GeneScope
