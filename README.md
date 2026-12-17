# GeneScope

Turns a DNA sequence into its amino acid chain. A Java project for the
Basics of Java Programming course (CS115BIC), RV College of Engineering.

Type a DNA sequence into the web page. GeneScope checks it, counts the
bases A, T, G and C with four threads, translates it from the first ATG
to the first stop codon, and explains every amino acid in plain words.

The pages are plain HTML and CSS with no JavaScript. All the logic is
in Java, and the pages are served by `HttpServer` from the JDK, so no
external library is needed.

## Run it

You need a JDK (version 11 or newer).

- Windows: double-click `run.bat`
- Linux / Mac: `sh run.sh`

Or by hand, from this folder:

```
javac -d out src/genescope/GeneScope.java
java -cp out genescope.GeneScope
```

Then open http://localhost:8080/ in a browser.

## Files

- `src/genescope/GeneScope.java` - all the Java code
- `web/index.html` - the analyser page
- `web/guide.html` - the amino acid guide page
- `web/style.css` - colours, layout and the turning DNA helix

## Team

Hrushikesh Irappa Juganavar, Runik Dantewadia, Sameer Kallapur and
Devesh Pandey. Guide: Prof. Chandrani Chakravorty.
