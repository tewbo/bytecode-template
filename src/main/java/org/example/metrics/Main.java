package org.example.metrics;

import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;

public class Main {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: <file.jar> [report.json]");
            return;
        }
        String jarPath = args[0];
        String reportPath = args.length > 1 ? args[1] : "report.json";

        try {
            Report report = MetricsCalculator.calculate(JarClassReader.read(jarPath));
            print(report);
            JsonMapper.builder().disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY).build()
                    .writerWithDefaultPrettyPrinter().writeValue(new File(reportPath), report);
            System.out.println("JSON report: " + reportPath);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private static void print(Report report) {
        for (ClassMetrics c : report.classes()) {
            System.out.println(c.name() + ": depth = " + c.inheritanceDepth()
                    + ", ABC = " + abcToString(c.abc())
                    + ", overridden methods = " + c.overriddenMethods()
                    + ", fields = " + c.fields());
        }

        ProjectMetrics p = report.project();
        System.out.println();
        System.out.println("Classes: " + p.classCount());
        System.out.println("Max inheritance depth: " + p.maxInheritanceDepth());
        System.out.println("Average inheritance depth: " + p.averageInheritanceDepth());
        System.out.println("ABC: " + abcToString(p.abc()));
        System.out.println("Average overridden methods: " + p.averageOverriddenMethods());
        System.out.println("Average fields: " + p.averageFields());
    }

    private static String abcToString(AbcMetric abc) {
        return "<" + abc.assignments() + ", " + abc.branches() + ", " + abc.conditions() + "> = " + abc.value();
    }
}
