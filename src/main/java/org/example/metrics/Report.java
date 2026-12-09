package org.example.metrics;

import java.util.List;

public record Report(ProjectMetrics project, List<ClassMetrics> classes) {
}
