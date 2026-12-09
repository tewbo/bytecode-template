package org.example.metrics.samples;

public class Loop {

    public static int sum(int[] values) {
        int total = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > 0) {
                total += values[i];
            }
        }
        return total;
    }
}
