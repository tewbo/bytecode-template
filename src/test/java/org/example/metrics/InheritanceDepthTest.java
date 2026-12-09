package org.example.metrics;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InheritanceDepthTest {

    private static final double DELTA = 1e-9;

    private final ClassNode base = TestClasses.generated("sample/Base", "java/lang/Object");
    private final ClassNode child = TestClasses.generated("sample/Child", "sample/Base");
    private final ClassNode grandChild = TestClasses.generated("sample/GrandChild", "sample/Child", "sample/Marker");
    private final ClassNode standalone = TestClasses.generated("sample/Standalone", "java/util/ArrayList");
    private final ClassNode marker = TestClasses.generatedInterface("sample/Marker");

    @Test
    void countsDepthAlongSuperclassChainInsideJar() {
        Report result = MetricsCalculator.calculate(List.of(base, child, grandChild, standalone, marker));

        assertEquals(0, TestClasses.metricsOf(result, "sample.Base").inheritanceDepth());
        assertEquals(1, TestClasses.metricsOf(result, "sample.Child").inheritanceDepth());
        assertEquals(2, TestClasses.metricsOf(result, "sample.GrandChild").inheritanceDepth());
        assertEquals(0, TestClasses.metricsOf(result, "sample.Standalone").inheritanceDepth());
    }

    @Test
    void aggregatesDepthOverClassesOnly() {
        ProjectMetrics project = MetricsCalculator.calculate(List.of(base, child, grandChild, standalone, marker))
                .project();

        assertEquals(4, project.classCount());
        assertEquals(2, project.maxInheritanceDepth());
        assertEquals(3.0 / 4, project.averageInheritanceDepth(), DELTA);
    }

    @Test
    void treatsClassWithMissingParentAsRoot() {
        Report result = MetricsCalculator.calculate(List.of(child, grandChild));

        assertEquals(0, TestClasses.metricsOf(result, "sample.Child").inheritanceDepth());
        assertEquals(1, TestClasses.metricsOf(result, "sample.GrandChild").inheritanceDepth());
        assertEquals(1, result.project().maxInheritanceDepth());
    }

    @Test
    void returnsZerosForEmptyProject() {
        ProjectMetrics project = MetricsCalculator.calculate(List.of()).project();

        assertEquals(0, project.classCount());
        assertEquals(0, project.maxInheritanceDepth());
        assertEquals(0, project.averageInheritanceDepth(), DELTA);
        assertEquals(0, project.averageOverriddenMethods(), DELTA);
        assertEquals(0, project.averageFields(), DELTA);
    }
}
