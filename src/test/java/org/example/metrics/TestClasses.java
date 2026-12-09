package org.example.metrics;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.List;

final class TestClasses {

    private TestClasses() {
    }

    static ClassNode compiled(Class<?> type) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes(type)).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }

    static List<ClassNode> compiled(Class<?>... types) {
        return Arrays.stream(types).map(TestClasses::compiled).toList();
    }

    static byte[] bytes(Class<?> type) {
        String resource = "/" + Type.getInternalName(type) + ".class";
        try (InputStream input = type.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Missing class file " + resource);
            }
            return input.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static ClassNode generated(String name, String superName, String... interfaces) {
        return generated(Opcodes.ACC_PUBLIC, name, superName, interfaces);
    }

    static ClassNode generatedInterface(String name, String... interfaces) {
        return generated(Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT,
                name, "java/lang/Object", interfaces);
    }

    private static ClassNode generated(int access, String name, String superName, String... interfaces) {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V21, access, name, null, superName, interfaces);
        return node;
    }

    static ClassMetrics metricsOf(Report result, Class<?> type) {
        return metricsOf(result, type.getName());
    }

    static ClassMetrics metricsOf(Report result, String name) {
        return result.classes().stream()
                .filter(metrics -> metrics.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No metrics for " + name));
    }
}
