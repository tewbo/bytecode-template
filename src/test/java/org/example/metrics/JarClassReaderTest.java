package org.example.metrics;

import org.example.metrics.samples.Circle;
import org.example.metrics.samples.Shape;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JarClassReaderTest {

    @TempDir
    Path directory;

    @Test
    void readsClassFilesAndSkipsServiceEntries() throws IOException {
        byte[] garbage = "not a class".getBytes(StandardCharsets.UTF_8);
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n".getBytes(StandardCharsets.UTF_8));
        entries.put("app/Shape.class", TestClasses.bytes(Shape.class));
        entries.put("app/Circle.class", TestClasses.bytes(Circle.class));
        entries.put("module-info.class", garbage);
        entries.put("app/package-info.class", garbage);
        entries.put("app/readme.txt", garbage);
        Path jar = TestJars.write(directory.resolve("app.jar"), entries);

        List<String> names = JarClassReader.read(jar.toString()).stream().map(node -> node.name).sorted().toList();

        assertEquals(List.of("org/example/metrics/samples/Circle", "org/example/metrics/samples/Shape"), names);
    }

    @Test
    void failsOnMissingFile() {
        assertThrows(IOException.class, () -> JarClassReader.read(directory.resolve("missing.jar").toString()));
    }
}
