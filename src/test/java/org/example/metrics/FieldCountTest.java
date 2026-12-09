package org.example.metrics;

import org.example.metrics.samples.Circle;
import org.example.metrics.samples.Color;
import org.example.metrics.samples.Constants;
import org.example.metrics.samples.Counter;
import org.example.metrics.samples.Point;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FieldCountTest {

    private static final double DELTA = 1e-9;

    @Test
    void countsStaticInstanceAndGeneratedFields() {
        Report result = MetricsCalculator.calculate(
                TestClasses.compiled(Counter.class, Color.class, Point.class, Circle.class));

        assertEquals(3, TestClasses.metricsOf(result, Counter.class).fields());
        assertEquals(3, TestClasses.metricsOf(result, Color.class).fields());
        assertEquals(2, TestClasses.metricsOf(result, Point.class).fields());
        assertEquals(1, TestClasses.metricsOf(result, Circle.class).fields());
    }

    @Test
    void averagesOverClassesExcludingInterfaces() {
        ProjectMetrics project = MetricsCalculator.calculate(
                TestClasses.compiled(Counter.class, Color.class, Point.class, Constants.class)).project();

        assertEquals(3, project.classCount());
        assertEquals(8 / 3.0, project.averageFields(), DELTA);
    }
}
