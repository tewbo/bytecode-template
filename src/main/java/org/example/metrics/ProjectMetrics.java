package org.example.metrics;

public record ProjectMetrics(
        int classCount,
        int maxInheritanceDepth,
        double averageInheritanceDepth,
        AbcMetric abc,
        double averageOverriddenMethods,
        double averageFields) {
}
