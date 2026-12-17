package genescope;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.util.Locale;

// Custom exception (Unit IV)
class InvalidBaseException extends Exception {
    private int position;

    InvalidBaseException(char ch, int pos) {
        super("Invalid base '" + ch + "' at position " + (pos + 1)
              + ". Use only A, T, G, C.");
        this.position = pos;
    }

    int getPosition() {
        return position;
    }
}

// Interface (Unit IV)
interface Translator {
    String translate();
}

// Parent class (Unit II, III)
abstract class Sequence {
    protected String seq;

    Sequence(String seq) {
        // remove spaces, tabs and line breaks typed in the text box
        this.seq = seq.toUpperCase().replaceAll("\\s", "");
    }

    abstract void validate() throws InvalidBaseException;
}

// Thread that counts one base (Unit V)
class BaseCounter extends Thread {
    private DNA dna;
    private char base;

    BaseCounter(DNA dna, char base) {
        this.dna = dna;
        this.base = base;
    }

    public void run() {
        int count = 0;
        for (int i = 0; i < dna.seq.length(); i++) {
            if (dna.seq.charAt(i) == base) {
                count++;
            }
        }
        dna.saveCount(base, count);
    }
}

// Child class: inheritance, interface, constructor overloading
class DNA extends Sequence implements Translator {
    private static final String ORDER = "TCAG";

    // Standard genetic code, rows in T, C, A, G order (like the textbook table)
    private static final String[] TABLE = {
        "Phe", "Phe", "Leu", "Leu",    // TTT TTC TTA TTG
        "Ser", "Ser", "Ser", "Ser",    // TCT TCC TCA TCG
        "Tyr", "Tyr", "Stop", "Stop",  // TAT TAC TAA TAG
        "Cys", "Cys", "Stop", "Trp",   // TGT TGC TGA TGG
        "Leu", "Leu", "Leu", "Leu",    // CTx
        "Pro", "Pro", "Pro", "Pro",    // CCx
        "His", "His", "Gln", "Gln",    // CAT CAC CAA CAG
        "Arg", "Arg", "Arg", "Arg",    // CGx
        "Ile", "Ile", "Ile", "Met",    // ATT ATC ATA ATG
        "Thr", "Thr", "Thr", "Thr",    // ACx
        "Asn", "Asn", "Lys", "Lys",    // AAT AAC AAA AAG
        "Ser", "Ser", "Arg", "Arg",    // AGT AGC AGA AGG
        "Val", "Val", "Val", "Val",    // GTx
        "Ala", "Ala", "Ala", "Ala",    // GCx
        "Asp", "Asp", "Glu", "Glu",    // GAT GAC GAA GAG
        "Gly", "Gly", "Gly", "Gly"     // GGx
    };

    private int[] counts = new int[4];   // A, T, G, C

    DNA(String seq) {
        super(seq);
    }

    DNA() {
        this("ATGGCCATTGTAATGGGCCGCTGAAAGGGTGCCCGATAG");   // sample sequence
    }

    void validate() throws InvalidBaseException {
        for (int i = 0; i < seq.length(); i++) {
            char ch = seq.charAt(i);
            if ("ATGC".indexOf(ch) == -1) {
                throw new InvalidBaseException(ch, i);
            }
        }
    }

    // Called by threads, so it is synchronized
    synchronized void saveCount(char base, int count) {
        counts["ATGC".indexOf(base)] = count;
    }

    // Starts one thread for each base and waits for all four to finish
    void countBases() throws InterruptedException {
        char[] bases = {'A', 'T', 'G', 'C'};
        BaseCounter[] threads = new BaseCounter[4];
        for (int i = 0; i < 4; i++) {
            threads[i] = new BaseCounter(this, bases[i]);
            threads[i].start();
        }
        for (int i = 0; i < 4; i++) {
            threads[i].join();
        }
    }

    int getCount(int i) {
        return counts[i];
    }

    double getPercent(int i) {
        return counts[i] * 100.0 / seq.length();
    }

    // Looks up one codon (3 bases) in the genetic code table
    String aminoAcid(String codon) {
        int index = 16 * ORDER.indexOf(codon.charAt(0))
                  + 4 * ORDER.indexOf(codon.charAt(1))
                  + ORDER.indexOf(codon.charAt(2));
        return TABLE[index];
    }

    // All codons that stand for one amino acid, for example "GCT GCC GCA GCG"
    static String codonsFor(String code) {
        String list = "";
        for (int i = 0; i < 64; i++) {
            if (TABLE[i].equals(code)) {
                String codon = "" + ORDER.charAt(i / 16) + ORDER.charAt((i / 4) % 4)
                             + ORDER.charAt(i % 4);
                list += codon + " ";
            }
        }
        return list.trim();
    }

    public String translate() {
        int start = seq.indexOf("ATG");
        if (start == -1) {
            return "No start codon (ATG) found";
        }
        String chain = "";
        for (int i = start; i + 3 <= seq.length(); i += 3) {
            String codon = seq.substring(i, i + 3);
            String amino = aminoAcid(codon);
            if (amino.equals("Stop")) {
                return chain + "  [stopped at " + codon + "]";
            }
            if (chain.length() > 0) {
                chain += "-";
            }
            chain += amino;
        }
        return chain + "  [no stop codon found]";
    }
}

// One amino acid with a description in everyday words.
// ALL is an array of objects, one for each of the 20 amino acids.
class AminoAcid {
    String code;        // short code used in the genetic code table
    String name;        // full name
    boolean fromFood;   // true if the body cannot make it
    String about;       // what it is known for

    AminoAcid(String code, String name, boolean fromFood, String about) {
        this.code = code;
        this.name = name;
        this.fromFood = fromFood;
        this.about = about;
    }

    static final AminoAcid[] ALL = {
        new AminoAcid("Ala", "Alanine", false,
            "Small and simple. Muscles use it to move energy around the body."),
        new AminoAcid("Arg", "Arginine", false,
            "Carries a positive charge. Helps blood vessels relax."),
        new AminoAcid("Asn", "Asparagine", false,
            "First discovered in asparagus, which gave it its name."),
        new AminoAcid("Asp", "Aspartic acid", false,
            "Carries a negative charge. One of the two acidic amino acids."),
        new AminoAcid("Cys", "Cysteine", false,
            "Contains sulphur. Forms links that hold a protein in shape, as in hair."),
        new AminoAcid("Gln", "Glutamine", false,
            "The most common amino acid in blood. Fuel for the gut and immune cells."),
        new AminoAcid("Glu", "Glutamic acid", false,
            "Gives food its savoury taste. Also carries signals in the brain."),
        new AminoAcid("Gly", "Glycine", false,
            "The smallest amino acid. A main part of collagen in skin and bone."),
        new AminoAcid("His", "Histidine", true,
            "The body makes histamine from it, the chemical behind allergies."),
        new AminoAcid("Ile", "Isoleucine", true,
            "A branched amino acid that muscles use for energy and repair."),
        new AminoAcid("Leu", "Leucine", true,
            "A branched amino acid that tells muscles to build new protein."),
        new AminoAcid("Lys", "Lysine", true,
            "Carries a positive charge. Needed to build collagen. Low in rice and wheat."),
        new AminoAcid("Met", "Methionine", true,
            "The starting amino acid of every protein. Contains sulphur."),
        new AminoAcid("Phe", "Phenylalanine", true,
            "The body turns it into tyrosine and then into adrenaline."),
        new AminoAcid("Pro", "Proline", false,
            "Ring shaped, so it puts a bend in the chain. Common in collagen."),
        new AminoAcid("Ser", "Serine", false,
            "Small. Often the spot where a protein is switched on or off."),
        new AminoAcid("Thr", "Threonine", true,
            "Found in the mucus that protects the lining of the gut."),
        new AminoAcid("Trp", "Tryptophan", true,
            "The largest amino acid. The body makes serotonin from it."),
        new AminoAcid("Tyr", "Tyrosine", false,
            "The body makes adrenaline, thyroid hormone and skin pigment from it."),
        new AminoAcid("Val", "Valine", true,
            "A branched amino acid that muscles use for energy.")
    };

    // Returns the amino acid with this short code, or null for "Stop"
    static AminoAcid find(String code) {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].code.equals(code)) {
                return ALL[i];
            }
        }
        return null;
    }
}

// Builds the HTML that shows the result. The page layout and colours
// are in web/index.html and web/style.css.
class ResultView {
    private static final String[] NAMES = {"Adenine", "Thymine", "Guanine", "Cytosine"};
    private static final String LETTERS = "ATGC";

    // Characters like < and & must be replaced before putting text in HTML
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;")
                   .replace(">", "&gt;").replace("\"", "&quot;");
    }

    static String number(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    // One coloured letter for each base
    static String colour(String bases) {
        String html = "";
        for (int i = 0; i < bases.length(); i++) {
            char ch = bases.charAt(i);
            html += "<b class=\"base-" + Character.toLowerCase(ch) + "\">" + ch + "</b>";
        }
        return html;
    }

    // A short code such as Met. Moving the mouse over it shows what it is,
    // and clicking it opens that amino acid on the guide page.
    // The pop-up box is made with CSS only (see .tip in style.css).
    static String hover(AminoAcid acid) {
        String source = acid.fromFood ? "From food only." : "Made by the body.";
        return "<a class=\"amino\" href=\"/guide#" + acid.code + "\">" + acid.code
             + "<span class=\"tip\"><b>" + acid.name + "</b>"
             + source + " " + acid.about + "</span></a>";
    }

    static String message(String text) {
        return "<section class=\"notice\"><p>" + escape(text) + "</p></section>";
    }

    // Error page: shows the sequence with the wrong letter marked
    static String error(DNA dna, InvalidBaseException e) {
        int pos = e.getPosition();
        String html = "<section class=\"notice error\">";
        html += "<h2>This sequence cannot be analysed</h2>";
        html += "<p>" + escape(e.getMessage()) + "</p>";
        html += "<p class=\"marked\">" + escape(dna.seq.substring(0, pos));
        html += "<mark>" + escape(dna.seq.substring(pos, pos + 1)) + "</mark>";
        html += escape(dna.seq.substring(pos + 1)) + "</p>";
        html += "</section>";
        return html;
    }

    static String build(DNA dna) {
        return composition(dna) + readingFrame(dna) + exportForm(dna);
    }

    // Buttons that download the result as a file. The sequence travels in a
    // hidden field, so no JavaScript is needed.
    private static String exportForm(DNA dna) {
        String html = "<form class=\"panel export\" method=\"post\" action=\"/export\">";
        html += "<h2>Save this result</h2>";
        html += "<p>Download the result as a file, or press Ctrl+P to print this page "
              + "or save it as a PDF.</p>";
        html += "<input type=\"hidden\" name=\"sequence\" value=\"" + dna.seq + "\">";
        html += "<div class=\"actions\">";
        html += "<button type=\"submit\" name=\"format\" value=\"txt\">"
              + "Download text file (.txt)</button>";
        html += "<button type=\"submit\" name=\"format\" value=\"csv\">"
              + "Download spreadsheet file (.csv)</button>";
        html += "</div></form>";
        return html;
    }

    // Part 1: count and percentage of each base
    private static String composition(DNA dna) {
        double gc = dna.getPercent(2) + dna.getPercent(3);
        String html = "<section class=\"panel\">";
        html += "<h2>Base composition</h2>";
        html += "<p>" + dna.seq.length() + " bases in total. G and C together make up "
              + number(gc) + "% (this is called the GC content).</p>";

        html += "<div class=\"lane\">";
        for (int i = 0; i < 4; i++) {
            char letter = Character.toLowerCase(LETTERS.charAt(i));
            html += "<span class=\"fill-" + letter + "\" style=\"width:"
                  + number(dna.getPercent(i)) + "%\"></span>";
        }
        html += "</div>";

        html += "<table class=\"bases\">";
        html += "<tr><th>Base</th><th>Count</th><th>Share</th></tr>";
        for (int i = 0; i < 4; i++) {
            char letter = Character.toLowerCase(LETTERS.charAt(i));
            html += "<tr><td><span class=\"key fill-" + letter + "\"></span>"
                  + NAMES[i] + " (" + LETTERS.charAt(i) + ")</td>"
                  + "<td>" + dna.getCount(i) + "</td>"
                  + "<td>" + number(dna.getPercent(i)) + "%</td></tr>";
        }
        html += "</table>";
        html += "<p class=\"small\">Each base was counted by its own thread.</p>";
        html += "</section>";
        return html;
    }

    // Part 2: the codons that were read, and the amino acid chain
    private static String readingFrame(DNA dna) {
        String seq = dna.seq;
        int start = seq.indexOf("ATG");

        String html = "<section class=\"panel\">";
        html += "<h2>Amino acid chain</h2>";
        if (start == -1) {
            html += "<p>No start codon (ATG) was found, so nothing was translated. "
                  + "ATG is the signal that tells the cell where to start reading.</p>";
            html += "</section>";
            return html;
        }

        String strip = "";
        if (start > 0) {
            strip += "<li class=\"unread\">" + seq.substring(0, start) + "</li>";
        }
        int amino = 0;
        int i = start;
        String stopCodon = "";
        while (i + 3 <= seq.length()) {
            String codon = seq.substring(i, i + 3);
            String name = dna.aminoAcid(codon);
            i += 3;
            if (name.equals("Stop")) {
                strip += "<li class=\"codon stop\">" + colour(codon)
                       + "<span class=\"amino\" tabindex=\"0\">Stop<span class=\"tip\">"
                       + "<b>Stop signal</b>Not an amino acid. It tells the cell that "
                       + "the chain is finished.</span></span></li>";
                stopCodon = codon;
                break;
            }
            AminoAcid acid = AminoAcid.find(name);
            strip += "<li class=\"codon\">" + colour(codon) + hover(acid) + "</li>";
            amino++;
        }
        if (i < seq.length()) {
            strip += "<li class=\"unread\">" + seq.substring(i) + "</li>";
        }

        // translate() comes from the Translator interface
        String chain = dna.translate();
        chain = chain.substring(0, chain.indexOf("  ["));

        html += "<p>This is the string of amino acids that the DNA above tells a cell "
              + "to join together. Each three-letter code is one amino acid.</p>";
        // every code in the chain gets its own pop-up explanation
        String[] codes = chain.split("-");
        String chainHtml = "";
        for (int k = 0; k < codes.length; k++) {
            if (k > 0) {
                chainHtml += "-";
            }
            chainHtml += hover(AminoAcid.find(codes[k]));
        }
        html += "<p class=\"chain\">" + chainHtml + "</p>";
        html += "<p class=\"small\">Point at a code to see what it is, or open the "
              + "<a href=\"/guide\">amino acid guide</a>.</p>";
        if (stopCodon.length() > 0) {
            html += "<p>" + amino + " amino acids. Translation stopped at the stop codon "
                  + stopCodon + ".</p>";
        } else {
            html += "<p>" + amino + " amino acids. No stop codon was found, so translation "
                  + "ran to the end of the sequence.</p>";
        }

        html += "<h3>How it was read</h3>";
        html += "<p>Reading starts at the first ATG (position " + (start + 1)
              + ") and takes three bases at a time. Grey bases were not read.</p>";
        html += "<ol class=\"frame\">" + strip + "</ol>";
        html += "</section>";
        return html;
    }

    // The second page: one card for each of the 20 amino acids
    static String directory() {
        String html = "";
        for (int i = 0; i < AminoAcid.ALL.length; i++) {
            AminoAcid acid = AminoAcid.ALL[i];
            String source = acid.fromFood ? "From food only" : "Made by the body";
            String kind = acid.fromFood ? "food" : "body";
            html += "<li class=\"entry " + kind + "\" id=\"" + acid.code + "\">"
                  + "<h3><span>" + acid.code + "</span> " + acid.name + "</h3>"
                  + "<p>" + acid.about + "</p>"
                  + "<p class=\"small\">" + source + ". Codons: "
                  + colourWords(DNA.codonsFor(acid.code)) + "</p></li>";
        }
        return html;
    }

    // Colours the bases of several codons separated by spaces
    private static String colourWords(String codons) {
        String[] words = codons.split(" ");
        String html = "";
        for (int i = 0; i < words.length; i++) {
            html += "<code>" + colour(words[i]) + "</code> ";
        }
        return html.trim();
    }
}

// Writes the result as plain text or as a CSV file for a spreadsheet
class ResultFile {
    private static final String[] NAMES = {"Adenine", "Thymine", "Guanine", "Cytosine"};
    private static final String LETTERS = "ATGC";

    static String text(DNA dna) {
        String out = "GeneScope result\r\n================\r\n\r\n";
        out += "DNA sequence : " + dna.seq + "\r\n";
        out += "Length       : " + dna.seq.length() + " bases\r\n\r\n";
        out += "Base composition\r\n";
        for (int i = 0; i < 4; i++) {
            String label = NAMES[i] + " (" + LETTERS.charAt(i) + ")";
            out += String.format(Locale.US, "  %-13s %4d   %6.2f%%\r\n",
                   label, dna.getCount(i), dna.getPercent(i));
        }
        out += String.format(Locale.US, "  GC content          %6.2f%%\r\n\r\n",
               dna.getPercent(2) + dna.getPercent(3));
        out += "Amino acid chain\r\n  " + dna.translate() + "\r\n\r\n";

        int start = dna.seq.indexOf("ATG");
        if (start != -1) {
            out += "Codon by codon (reading starts at position " + (start + 1) + ")\r\n";
            for (int i = start; i + 3 <= dna.seq.length(); i += 3) {
                String codon = dna.seq.substring(i, i + 3);
                String code = dna.aminoAcid(codon);
                AminoAcid acid = AminoAcid.find(code);
                if (acid == null) {
                    out += "  " + codon + "  Stop\r\n";
                    break;
                }
                out += "  " + codon + "  " + code + "  " + acid.name + "\r\n";
            }
        }
        return out;
    }

    static String csv(DNA dna) {
        String out = "Section,Item,Value,Detail\r\n";
        out += "Sequence,DNA," + dna.seq + "," + dna.seq.length() + " bases\r\n";
        for (int i = 0; i < 4; i++) {
            out += "Base," + NAMES[i] + "," + dna.getCount(i) + ","
                 + String.format(Locale.US, "%.2f%%", dna.getPercent(i)) + "\r\n";
        }
        int start = dna.seq.indexOf("ATG");
        if (start != -1) {
            int position = start + 1;
            for (int i = start; i + 3 <= dna.seq.length(); i += 3) {
                String codon = dna.seq.substring(i, i + 3);
                String code = dna.aminoAcid(codon);
                AminoAcid acid = AminoAcid.find(code);
                String name = (acid == null) ? "Stop signal" : acid.name;
                out += "Codon at " + position + "," + codon + "," + code + ","
                     + name + "\r\n";
                if (acid == null) {
                    break;
                }
                position += 3;
            }
        }
        return out;
    }
}

// Answers every request that the browser sends
class PageHandler implements HttpHandler {
    private File webFolder;

    PageHandler(File webFolder) {
        this.webFolder = webFolder;
    }

    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();

        if (path.equals("/style.css")) {
            send(exchange, "text/css", readFile("style.css"));
        } else if (path.equals("/guide")) {
            String page = readFile("guide.html");
            page = page.replace("{{DIRECTORY}}", ResultView.directory());
            send(exchange, "text/html", page);
        } else if (path.equals("/export") && exchange.getRequestMethod().equals("POST")) {
            String form = new String(exchange.getRequestBody().readAllBytes(), "UTF-8");
            export(exchange, field(form, "sequence"), field(form, "format"));
        } else if (path.equals("/analyze") && exchange.getRequestMethod().equals("POST")) {
            String form = new String(exchange.getRequestBody().readAllBytes(), "UTF-8");
            String input = field(form, "sequence").trim();
            boolean sample = field(form, "action").equals("sample");
            showPage(exchange, input, sample);
        } else {
            String welcome = ResultView.message(
                "Results will appear here after you analyse a sequence.");
            send(exchange, "text/html", fillPage("", welcome));
        }
    }

    // Runs the analysis and sends the finished page
    private void showPage(HttpExchange exchange, String input, boolean sample)
            throws IOException {
        if (input.length() == 0 && !sample) {
            String ask = ResultView.message(
                "Type a DNA sequence first, or load the sample sequence.");
            send(exchange, "text/html", fillPage("", ask));
            return;
        }

        DNA dna;
        if (sample) {
            dna = new DNA();
        } else {
            dna = new DNA(input);
        }

        String result;
        try {
            dna.validate();
            dna.countBases();
            result = ResultView.build(dna);
        } catch (InvalidBaseException e) {
            result = ResultView.error(dna, e);
        } catch (InterruptedException e) {
            result = ResultView.message("Counting was interrupted. Please try again.");
        } finally {
            System.out.println("Analysis complete for " + dna.seq.length() + " bases.");
        }

        String shown = sample ? dna.seq : input;
        send(exchange, "text/html", fillPage(shown, result));
    }

    // Sends the result as a file that the browser saves
    private void export(HttpExchange exchange, String input, String format)
            throws IOException {
        DNA dna = new DNA(input);
        if (dna.seq.length() == 0) {
            String note = ResultView.message("Nothing to save yet.");
            send(exchange, "text/html", fillPage("", note));
            return;
        }
        try {
            dna.validate();
            dna.countBases();
        } catch (InvalidBaseException | InterruptedException e) {
            String note = ResultView.message(e.getMessage());
            send(exchange, "text/html", fillPage(input, note));
            return;
        }
        String name = "genescope-result." + (format.equals("csv") ? "csv" : "txt");
        String body = format.equals("csv") ? ResultFile.csv(dna) : ResultFile.text(dna);
        exchange.getResponseHeaders().set("Content-Disposition",
                                          "attachment; filename=\"" + name + "\"");
        send(exchange, format.equals("csv") ? "text/csv" : "text/plain", body);
    }

    // Puts the sequence and the result into the HTML page
    private String fillPage(String sequence, String result) throws IOException {
        String page = readFile("index.html");
        page = page.replace("{{SEQUENCE}}", ResultView.escape(sequence));
        page = page.replace("{{RESULT}}", result);
        return page;
    }

    private String readFile(String name) throws IOException {
        File file = new File(webFolder, name);
        return new String(Files.readAllBytes(file.toPath()), "UTF-8");
    }

    // Form data looks like: sequence=ATGGCC&action=analyse
    private String field(String form, String name) throws IOException {
        String[] pairs = form.split("&");
        for (int i = 0; i < pairs.length; i++) {
            String[] parts = pairs[i].split("=", 2);
            if (parts[0].equals(name) && parts.length == 2) {
                return URLDecoder.decode(parts[1], "UTF-8");
            }
        }
        return "";
    }

    private void send(HttpExchange exchange, String type, String text) throws IOException {
        byte[] bytes = text.getBytes("UTF-8");
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
    }
}

public class GeneScope {
    public static void main(String[] args) {
        System.out.println("=== GeneScope: DNA to Amino Acid Chain ===");

        File webFolder = findWebFolder();
        if (webFolder == null) {
            System.out.println("Error: the 'web' folder (index.html, style.css) "
                             + "was not found.");
            System.out.println("Run the program from the GeneScope project folder.");
            return;
        }

        // Try port 8080 first; if it is busy, try the next few ports
        for (int port = 8080; port < 8090; port++) {
            try {
                InetSocketAddress socket = new InetSocketAddress("localhost", port);
                HttpServer server = HttpServer.create(socket, 0);
                server.createContext("/", new PageHandler(webFolder));
                server.start();

                String address = "http://localhost:" + port + "/";
                System.out.println("GeneScope is running. Open " + address
                                 + " in a browser.");
                System.out.println("Press Ctrl+C (or the Stop button) to close it.");
                openBrowser(address);
                return;
            } catch (IOException e) {
                System.out.println("Port " + port + " is busy, trying the next one.");
            }
        }
        System.out.println("Error: could not start GeneScope on ports 8080 to 8089.");
    }

    // The web folder is next to src when run from the project folder
    static File findWebFolder() {
        String[] places = {"web", "../web", "../../web", "src/web"};
        for (int i = 0; i < places.length; i++) {
            File folder = new File(places[i]);
            if (new File(folder, "index.html").exists()) {
                return folder;
            }
        }
        return null;
    }

    static void openBrowser(String address) {
        try {
            Desktop.getDesktop().browse(new URI(address));
        } catch (Exception e) {
            // No browser could be opened automatically; the address is printed above
        }
    }
}
