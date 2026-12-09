package org.example.metrics;

public record AbcMetric(long assignments, long branches, long conditions, double value) {

    public static AbcMetric of(long assignments, long branches, long conditions) {
        return new AbcMetric(assignments, branches, conditions,
                Math.sqrt(assignments * assignments + branches * branches + conditions * conditions));
    }

    public AbcMetric plus(AbcMetric other) {
        return of(assignments + other.assignments, branches + other.branches, conditions + other.conditions);
    }
}
