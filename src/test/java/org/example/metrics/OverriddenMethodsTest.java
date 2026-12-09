package org.example.metrics;

import org.example.metrics.samples.AbstractShape;
import org.example.metrics.samples.Circle;
import org.example.metrics.samples.Handler;
import org.example.metrics.samples.Shape;
import org.example.metrics.samples.StringHandler;
import org.example.metrics.samples.other.Square;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OverriddenMethodsTest {

    private static final double DELTA = 1e-9;

    @Test
    void countsOverridesAndImplementationsButNotOverloadsStaticOrPrivateMatches() {
        Report result = MetricsCalculator.calculate(
                TestClasses.compiled(Shape.class, AbstractShape.class, Circle.class));

        assertEquals(4, TestClasses.metricsOf(result, Circle.class).overriddenMethods());
        assertEquals(1, TestClasses.metricsOf(result, AbstractShape.class).overriddenMethods());
    }

    @Test
    void ignoresPackagePrivateMethodsOfAncestorFromAnotherPackage() {
        Report result = MetricsCalculator.calculate(
                TestClasses.compiled(Shape.class, AbstractShape.class, Square.class));

        assertEquals(2, TestClasses.metricsOf(result, Square.class).overriddenMethods());
    }

    @Test
    void recognizesGenericImplementationThroughBridgeMethod() {
        Report result = MetricsCalculator.calculate(
                TestClasses.compiled(Handler.class, StringHandler.class));

        assertEquals(1, TestClasses.metricsOf(result, StringHandler.class).overriddenMethods());
    }

    @Test
    void ignoresAncestorsMissingFromJar() {
        Report result = MetricsCalculator.calculate(
                TestClasses.compiled(Circle.class, StringHandler.class));

        assertEquals(0, TestClasses.metricsOf(result, Circle.class).overriddenMethods());
        assertEquals(0, TestClasses.metricsOf(result, StringHandler.class).overriddenMethods());
    }

    @Test
    void averagesOverClassesOnly() {
        Report result = MetricsCalculator.calculate(TestClasses.compiled(
                Shape.class, AbstractShape.class, Circle.class, Handler.class, StringHandler.class));

        assertEquals(3, result.project().classCount());
        assertEquals((1 + 4 + 1) / 3.0, result.project().averageOverriddenMethods(), DELTA);
    }
}
