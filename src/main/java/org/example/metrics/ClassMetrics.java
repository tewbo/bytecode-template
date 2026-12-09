package org.example.metrics;

public record ClassMetrics(String name, int inheritanceDepth, AbcMetric abc, int overriddenMethods, int fields) {
}
