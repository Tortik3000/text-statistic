package info.kgeorgiy.ja.kinziabulatov.i18n;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.*;
import java.util.*;
import java.util.function.Predicate;
import java.nio.file.*;

import info.kgeorgiy.ja.kinziabulatov.i18n.Stats.StatType;


public class TextStatistics {
    private static final String BUNDLE_NAME = "info.kgeorgiy.ja.kinziabulatov.i18n.resources.Messages";

    private static final Map<Stats.StatType, String> typeToString = Map.of(
            StatType.SENTENCE, "sentence",
            StatType.WORD, "word",
            StatType.NUMBER, "number",
            StatType.DATE, "date",
            StatType.CURRENCY, "currency"
    );

    public static void main(String[] args) {
        if (args == null || args.length != 4 || Arrays.stream(args).anyMatch(Objects::isNull)) {
            System.err.println("Usage: TextStatistics <text locale> <output locale> <input file> <output file>");
            return;
        }
        
        try {
            String inputText = readFile(args[2]);

            final Path outputFile = Path.of(args[3]);
            final Path parent = outputFile.getParent();
            if (parent != null) {
                 Files.createDirectories(parent);
            }
            final File out = new File(args[3]);
            final File in = new File(args[2]);

            ProcessStatistics pb = new ProcessStatistics(args[0], args[1], inputText);
            pb.analyzeAndWrite(out, in);
        } catch (MissingResourceException e) {
            System.err.println("Missing resource: " + e.getMessage());
        } catch (IOException e) {
            System.err.println("I/O error: " + e.getMessage());
        } catch (ParseException e) {
            System.err.println("Parse error: " + e.getMessage());
        }
    }

    private static String readFile(String filename) throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader(filename, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        }
    }
}
