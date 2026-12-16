package com.example.studenthubapp;

import java.util.Locale;

/**
 * Works out a weighted average. Plain Java on purpose: it uses nothing from Android or Firebase,
 * so it can be tested on a computer without a phone.
 *
 * How it is used: make one calculator, call add(score, weight) for every grade, then read getAverage().
 * It is an "accumulator": it does not keep the grades, only two running totals.
 *
 * Weighted average = sum(score * weight) / sum(weight).
 * Example: Math 90 (5 units) and English 80 (3 units): (90*5 + 80*3) / (5+3) = 690 / 8 = 86.25.
 * A plain average would say 85, but Math counts more because it has more units.
 */
public class GradeCalculator {

    private double weightedSum; // sum of score * weight
    private double totalWeight; // sum of weight

    /** Adds one grade. A weight of 0 or less makes no sense, so such a grade is ignored. */
    public void add(double score, double weight) {
        if (weight <= 0) {
            return;
        }
        weightedSum += score * weight;
        totalWeight += weight;
    }

    /** The weighted average, or 0 when nothing was added (we must not divide by 0). */
    public double getAverage() {
        if (totalWeight == 0) {
            return 0;
        }
        return weightedSum / totalWeight;
    }

    public double getTotalWeight() {
        return totalWeight;
    }

    public boolean isEmpty() {
        return totalWeight == 0;
    }

    /**
     * The score the student needs on the next grade to bring the average up (or down) to the target.
     *
     * The algebra. Call the unknown score x:
     *   new average = (currentAverage * currentWeight + x * nextWeight) / (currentWeight + nextWeight)
     * We want the new average to equal targetAverage:
     *   targetAverage * (currentWeight + nextWeight) = currentAverage * currentWeight + x * nextWeight
     *   x * nextWeight = targetAverage * (currentWeight + nextWeight) - currentAverage * currentWeight
     *   x = (targetAverage * (currentWeight + nextWeight) - currentAverage * currentWeight) / nextWeight
     *
     * The answer can be above 100 (the target cannot be reached with one grade) or 0 and below
     * (the student is already there). The screen explains those cases; here we only do the maths.
     * nextWeight must be more than 0, otherwise we would divide by 0.
     */
    public static double scoreNeeded(double currentAverage, double currentWeight,
                                     double targetAverage, double nextWeight) {
        if (nextWeight <= 0) {
            throw new IllegalArgumentException("nextWeight must be more than 0");
        }
        double totalNeeded = targetAverage * (currentWeight + nextWeight);
        double alreadyHave = currentAverage * currentWeight;
        return (totalNeeded - alreadyHave) / nextWeight;
    }

    /** A number with one digit after the point, e.g. 87.4. Used for averages. */
    public static String oneDecimal(double value) {
        return String.format(Locale.getDefault(), "%.1f", value);
    }

    /** A whole number without ".0" (5, not 5.0); anything else with one digit after the point (2.5). */
    public static String formatNumber(double value) {
        if (value == Math.rint(value)) {
            return String.format(Locale.getDefault(), "%d", (long) value);
        }
        return oneDecimal(value);
    }
}
