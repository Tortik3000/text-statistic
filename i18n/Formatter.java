package info.kgeorgiy.ja.kinziabulatov.i18n;

import java.text.DateFormat;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.text.ParsePosition;

import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class Formatter {
    private final ResourceBundle bundle;

    private final List<DateFormat> dateFormats;
    private final NumberFormat currencyFormat;
    private final NumberFormat numberFormat;

    public Formatter(Locale inputLocale, Locale outputLocale, ResourceBundle bundle) {
        this.bundle = bundle;

        dateFormats = List.of(
                DateFormat.getDateInstance(DateFormat.FULL, inputLocale),
                DateFormat.getDateInstance(DateFormat.LONG, inputLocale),
                DateFormat.getDateInstance(DateFormat.MEDIUM, inputLocale),
                DateFormat.getDateInstance(DateFormat.SHORT, inputLocale)
        );

        currencyFormat = NumberFormat.getCurrencyInstance(inputLocale);
        currencyFormat.setGroupingUsed(true);

        numberFormat = NumberFormat.getNumberInstance(inputLocale);
        numberFormat.setGroupingUsed(true);
    }

    public Number checkNumber(ParsePosition pos, String text) {
        Number number = numberFormat.parse(text, pos);
        if (number == null){
            number = currencyFormat.parse(text, pos);
        }
        return number;
    }

    public Number checkCurrency(ParsePosition pos, String text) {
        return currencyFormat.parse(text, pos);
    }

    public Date checkDate(ParsePosition pos, String text) {
        Date date = null;
        for  (DateFormat dateFormat : dateFormats) {
            date = dateFormat.parse(text, pos);
            if (date != null){
                return date;
            }
        }
        return date;
    }

    public String formatAndBundle(String key, String... options) {
        String template = bundle.getString(key);
        String str = MessageFormat.format(template, (Object[])options);
        return bundle.getString(str);
    }

    public String format(String key, String... options) {
        String template = bundle.getString(key);
        return MessageFormat.format(template, (Object[])options);
    }
}
