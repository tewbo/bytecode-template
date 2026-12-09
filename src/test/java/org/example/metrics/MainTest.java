package org.example.metrics;

import org.example.metrics.samples.AbstractShape;
import org.example.metrics.samples.Circle;
import org.example.metrics.samples.Shape;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MainTest {

    @TempDir
    Path directory;

    @Test
    void writesJsonReport() throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("Shape.class", TestClasses.bytes(Shape.class));
        entries.put("AbstractShape.class", TestClasses.bytes(AbstractShape.class));
        entries.put("Circle.class", TestClasses.bytes(Circle.class));
        Path jar = TestJars.write(directory.resolve("shapes.jar"), entries);
        Path report = directory.resolve("report.json");

        Main.main(new String[]{jar.toString(), report.toString()});

        JsonNode json = JsonMapper.builder().build().readTree(report.toFile());
        assertEquals(2, json.get("project").get("classCount").asInt());
        assertEquals(1, json.get("project").get("maxInheritanceDepth").asInt());
        JsonNode circle = json.get("classes").get(1);
        assertEquals("org.example.metrics.samples.Circle", circle.get("name").asString());
        assertEquals(4, circle.get("overriddenMethods").asInt());
        assertEquals(1, circle.get("fields").asInt());
    }
}
