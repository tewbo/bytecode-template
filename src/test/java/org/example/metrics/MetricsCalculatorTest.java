package org.example.metrics;

import org.example.metrics.samples.AbstractShape;
import org.example.metrics.samples.Circle;
import org.example.metrics.samples.Handler;
import org.example.metrics.samples.Loop;
import org.example.metrics.samples.Shape;
import org.example.metrics.samples.StringHandler;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MetricsCalculatorTest {

    private final Report report = calculate(
            Shape.class, AbstractShape.class, Circle.class, Handler.class, StringHandler.class, Loop.class);

    @Test
    void inheritanceDepth() {
        assertEquals(0, metrics(AbstractShape.class).inheritanceDepth());
        assertEquals(1, metrics(Circle.class).inheritanceDepth());
        assertEquals(1, report.project().maxInheritanceDepth());
        assertEquals(4, report.project().classCount());
    }

    @Test
    void abc() {
        assertEquals(AbcMetric.of(3, 1, 2), metrics(Loop.class).abc());
    }

    @Test
    void overriddenMethods() {
        assertEquals(4, metrics(Circle.class).overriddenMethods());
        assertEquals(1, metrics(StringHandler.class).overriddenMethods());
    }

    @Test
    void fields() {
        assertEquals(1, metrics(Circle.class).fields());
        assertEquals(0, metrics(Loop.class).fields());
    }

    private ClassMetrics metrics(Class<?> type) {
        return report.classes().stream().filter(c -> c.name().equals(type.getName())).findFirst().orElseThrow();
    }

    private static Report calculate(Class<?>... types) {
        List<ClassNode> nodes = new ArrayList<>();
        for (Class<?> type : types) {
            try (InputStream input = type.getResourceAsStream(type.getSimpleName() + ".class")) {
                ClassNode node = new ClassNode();
                new ClassReader(input).accept(node, 0);
                nodes.add(node);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return MetricsCalculator.calculate(nodes);
    }
}
