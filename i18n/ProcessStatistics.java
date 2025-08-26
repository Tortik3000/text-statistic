package info.kgeorgiy.ja.kinziabulatov.i18n;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.*;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

public class ProcessStatistics {
    private static final String BUNDLE_NAME = "info.kgeorgiy.ja.kinziabulatov.i18n.resources.Messages";

    private final Locale inputLocale;
    private final Locale outputLocale;
    private final ResourceBundle bundle;
    private final String text;
    private final Formatter formatter;

    private static final Map<Stats.StatType, String> typeToString = Map.of(
            Stats.StatType.SENTENCE, "sentence",
            Stats.StatType.WORD, "word",
            Stats.StatType.NUMBER, "number",
            Stats.StatType.DATE, "date",
            Stats.StatType.CURRENCY, "currency"
    );

    public ProcessStatistics(String input, String output, String text) {
        inputLocale = Locale.forLanguageTag(input);
        outputLocale = Locale.forLanguageTag(output);
        bundle = ResourceBundle.getBundle(BUNDLE_NAME, outputLocale);
        this.text = text;

        formatter = new Formatter(inputLocale, outputLocale, bundle);
    }


    public void analyzeAndWrite(File outputFile, File inputFile )
            throws IOException, ParseException {
        List<Stats<?>> statsList = List.of(
                collectSentences(),
                collectWords(),
                collectNumbers(),
                collectMoney(),
                collectDates()
        );


        try (PrintWriter writer = new PrintWriter(new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outputFile), StandardCharsets.UTF_8)))) {

            String analyzeTemplate = bundle.getString("analyzed_file");
            String twoArgsTemplate = bundle.getString("two_args");

            writer.println(MessageFormat.format(analyzeTemplate, inputFile.getName()));
            writer.println(bundle.getString("summary"));

            NumberFormat intFormat = NumberFormat.getNumberInstance(outputLocale);
            intFormat.setGroupingUsed(true);

            for (Stats<?> stats : statsList) {
                long count = stats.getCount();
                String template_count = bundle.getString("template_count");
                String stringType = typeToString.get(stats.getType());
                writer.println(MessageFormat.format(twoArgsTemplate,
                        bundle.getString(MessageFormat.format(template_count, stringType)), intFormat.format(count)));
            }

            for (Stats<?> stats : statsList) {
                writeStats(writer, stats);
            }
        }
    }


    private <T> void writeStats(
            PrintWriter writer,  Stats<T> stats) {
        NumberFormat numberFormat = NumberFormat.getInstance(outputLocale);
        numberFormat.setGroupingUsed(false);
        numberFormat.setMinimumFractionDigits(1);
        numberFormat.setMaximumFractionDigits(3);

        NumberFormat intFormat = NumberFormat.getNumberInstance(outputLocale);
        intFormat.setGroupingUsed(true);
        intFormat.setMinimumFractionDigits(0);

        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(outputLocale);
        DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM, outputLocale);

        String stringType = typeToString.get(stats.getType());

        String title = formatter.formatAndBundle("template_stats", stringType);
        writer.println(title);

        String number = formatter.formatAndBundle("template_number", stringType);
        String min = formatter.formatAndBundle("template_minimal", stringType);
        String max = formatter.formatAndBundle("template_maximal", stringType);


        writer.println(formatter.format("distinct",
                number,intFormat.format(stats.getCount()),
                intFormat.format(stats.getUniqueCount())));
        if (stats.count == 0){
            return;
        }

        String average = formatter.formatAndBundle("template_average", stringType);
        switch (stats.getType()) {
            case Stats.StatType.SENTENCE, Stats.StatType.WORD:
                writer.println(formatter.format("two_args_string", min, (String) stats.getMin()));
                writer.println(formatter.format("two_args_string", max, (String) stats.getMax()));

                String minLen = formatter.formatAndBundle("template_min_len", stringType);
                String maxLen = formatter.formatAndBundle("template_max_len", stringType);

                ValueWithElement<T> minValue = stats.getMinValue();
                ValueWithElement<T> maxValue = stats.getMaxValue();

                writer.println(formatter.format("three_args_string", minLen, intFormat.format(minValue.value()),(String) minValue.element()));
                writer.println(formatter.format("three_args_string", maxLen, intFormat.format(maxValue.value()),(String) maxValue.element()));
                writer.println(formatter.format("two_args", average,  numberFormat.format(stats.getAverageValue())));
                break;
            case Stats.StatType.NUMBER:
                writer.println(formatter.format("two_args", min, numberFormat.format(stats.getMin())));
                writer.println(formatter.format("two_args", max, numberFormat.format(stats.getMax())));
                writer.println(formatter.format("two_args", average, numberFormat.format(stats.getAverageValue())));
                break;
            case Stats.StatType.CURRENCY:
                writer.println(formatter.format("two_args", min, currencyFormat.format(stats.getMin())));
                writer.println(formatter.format("two_args", max, currencyFormat.format(stats.getMax())));
                writer.println(formatter.format("two_args", average, currencyFormat.format(stats.getAverageValue())));
                break;
            case Stats.StatType.DATE:
                writer.println(formatter.format("two_args", min, dateFormat.format(stats.getMin())));
                writer.println(formatter.format("two_args", max, dateFormat.format(stats.getMax())));
                writer.println(formatter.format("two_args", average, dateFormat.format(stats.getAverageValue())));
                break;
        }
    }


    private Stats<String> collectSentences() {
        BreakIterator iterator = BreakIterator.getSentenceInstance(inputLocale);
        return collectStrings(iterator, s -> true, Stats.StatType.SENTENCE);
    }

    private Stats<String> collectWords() {
        BreakIterator iterator = BreakIterator.getWordInstance(inputLocale);
        return collectStrings(iterator,  s -> s.chars().anyMatch(Character::isLetter), Stats.StatType.WORD);
    }

    private Stats<String> collectStrings(BreakIterator iterator, Predicate<String> filter, Stats.StatType type) {
        Collator collator = Collator.getInstance(inputLocale);
        Comparator<String> stringComparator = collator::compare;

        iterator.setText(text);
        Stats<String> stats = new Stats<>(type, stringComparator, s -> (double) s.length());
        int start = iterator.first();

        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            String item = text.substring(start, end).trim();
            if (filter.test(item) && !item.isEmpty()) {
                stats.add(item.replaceAll("\\s+", " "));
            }
        }
        return stats;
    }

    private Stats<Number> collectMoney() {
        return collectWithParser(
                Stats.StatType.CURRENCY,
                formatter::checkCurrency,
                Comparator.comparingDouble(Number::doubleValue),
                Number::doubleValue
        );
    }



    private Stats<Date> collectDates() {
        BreakIterator iterator = BreakIterator.getWordInstance(inputLocale);
        iterator.setText(text);
        int start = iterator.first();

        Stats<Date> stats = new Stats<>(Stats.StatType.DATE, Date::compareTo, date -> (double) date.getTime());
        ParsePosition position = new ParsePosition(0);
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            if (start >= position.getIndex()) {
                position.setIndex(start);
                Date date = formatter.checkDate(position, text);
                if (date != null){
                    stats.add(date);
                }
            }
        }
        return stats;
    }

    private Stats<Number> collectNumbers() {
        return collectWithParser(
                Stats.StatType.NUMBER,
                formatter::checkNumber,
                Comparator.comparingDouble(Number::doubleValue),
                Number::doubleValue
        );
    }

    private <T> Stats<T> collectWithParser(
            Stats.StatType type, Parser<T> parser,
            Comparator<T> comparator, Function<T, Double> valueFunction) {

        Stats<T> stats = new Stats<>(type, comparator, valueFunction);
        ParsePosition position = new ParsePosition(0);
        while (position.getIndex() < text.length()) {
            int current = position.getIndex();
            T value = parser.parse(position, text);
            if (value != null) {
                stats.add(value);
            } else {
                position.setIndex(current + 1);
            }
        }

        return stats;
    }

    @FunctionalInterface
    private interface Parser<T> {
        T parse(ParsePosition position, String text);
    }
}
