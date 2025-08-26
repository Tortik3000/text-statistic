package info.kgeorgiy.ja.kinziabulatov.i18n;

import java.util.*;
import java.util.function.Function;

public class Stats<T>{
    public int count = 0;
    private final Set<T> uniqueItems = new HashSet<>();
    private double sum;
    private final StatType type;
    private T min;
    private T max;
    private int minLen = Integer.MAX_VALUE;
    private int maxLen = -1;
    private T minLenVal;
    private T maxLenVal;

    private final Comparator<T> comparator;
    private final Function<T,Double> toValue;

    public enum StatType {
        SENTENCE,
        WORD,
        NUMBER,
        CURRENCY,
        DATE
    }

    public Stats(StatType statType, Comparator<T> comparator,  Function<T,Double> toValue) {
        this.comparator = comparator;
        this.toValue = toValue;
        this.type = statType;
    }

    public void add(T item) {
        count++;
        uniqueItems.add(item);

        sum += toValue.apply(item);
        if (min == null) {
            min = item;
            max = item;
        }
        min = comparator.compare(min, item) > 0 ? item : min;
        max = comparator.compare(max, item) < 0 ? item : max;
        if (item instanceof String) {
            int len = item.toString().length();
            if (minLenVal == null || len < minLen) {
                minLen = len;
                minLenVal = item;
            }
            if (maxLenVal == null || len > maxLen) {
                maxLen = len;
                maxLenVal = item;
            }
        }
    }

    public int getUniqueCount() {
        return uniqueItems.size();
    }

    public T getMin() {
        return min;
    }

    public T getMax() {
        return max;
    }

    public ValueWithElement<T> getMaxValue(){
        return new ValueWithElement<>(maxLenVal, maxLen);
    }

    public ValueWithElement<T> getMinValue(){
        return new ValueWithElement<>(minLenVal, minLen);
    }



    public double getAverageValue() {
        return sum/((double)count);
    }

    public StatType getType() {
        return type;
    }

    public int getCount() {
        return count;
    }
}
