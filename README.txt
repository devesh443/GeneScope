GeneScope - DNA to Amino Acid Chain
===================================

What it does
------------
Type a DNA sequence into the web page. GeneScope checks it, counts the
bases A, T, G and C with four threads, and translates it into an amino
acid chain from the first ATG to the first stop codon.

Every amino acid in the result can be pointed at to see what it is,
and clicking it opens the second page, the amino acid guide, which
explains DNA and all 20 amino acids in everyday words. The result can
be downloaded as a text file or a CSV file, or printed with Ctrl+P.

Files
-----
src/genescope/GeneScope.java   all the Java code (package genescope)
web/index.html                 the analyser page (HTML)
web/guide.html                 the amino acid guide page (HTML)
web/style.css                  colours, layout and the turning DNA helix (CSS)
run.bat / run.sh               compile and start in one step

How to run
----------
You need a JDK (version 11 or newer). No other libraries are needed.

Windows:      double-click run.bat
Linux / Mac:  sh run.sh

Or by hand, from the GeneScope folder:
    javac -d out src/genescope/GeneScope.java
    java -cp out genescope.GeneScope

The program prints an address such as http://localhost:8080/ and opens
it in your browser. If the browser does not open, type the address in.
To stop the program press Ctrl+C in the terminal (or the Stop button in
your IDE).

In an IDE (NetBeans, Eclipse, IntelliJ, VS Code)
------------------------------------------------
Open the GeneScope folder as the project and run GeneScope.java.
The "web" folder must stay in the project folder, next to "src".

Test inputs
-----------
(sample button)             Met-Ala-Ile-Val-Met-Gly-Arg, stopped at TGA
ATGGCCATXGTAATGGGC          error: invalid base 'X' at position 9
TTTCCCGGGAAA                no start codon (ATG) found
ATGGCCATTGTAGG              Met-Ala-Ile-Val, no stop codon found
