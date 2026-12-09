package org.example.metrics;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MetricsCalculator {

    private final Map<String, ClassNode> classes = new HashMap<>();

    private MetricsCalculator(List<ClassNode> nodes) {
        for (ClassNode node : nodes) {
            classes.put(node.name, node);
        }
    }

    public static Report calculate(List<ClassNode> nodes) {
        return new MetricsCalculator(nodes).calculate();
    }

    private Report calculate() {
        List<ClassMetrics> metrics = classes.values().stream()
                .filter(node -> (node.access & Opcodes.ACC_INTERFACE) == 0)
                .sorted(Comparator.comparing(node -> node.name))
                .map(node -> new ClassMetrics(
                        node.name.replace('/', '.'),
                        inheritanceDepth(node),
                        abc(node),
                        overriddenMethods(node),
                        node.fields.size()))
                .toList();

        ProjectMetrics project = new ProjectMetrics(
                metrics.size(),
                metrics.stream().mapToInt(ClassMetrics::inheritanceDepth).max().orElse(0),
                metrics.stream().mapToInt(ClassMetrics::inheritanceDepth).average().orElse(0),
                metrics.stream().map(ClassMetrics::abc).reduce(AbcMetric.of(0, 0, 0), AbcMetric::plus),
                metrics.stream().mapToInt(ClassMetrics::overriddenMethods).average().orElse(0),
                metrics.stream().mapToInt(ClassMetrics::fields).average().orElse(0));
        return new Report(project, metrics);
    }

    private int inheritanceDepth(ClassNode node) {
        int depth = 0;
        ClassNode parent = classes.get(node.superName);
        while (parent != null) {
            depth++;
            parent = classes.get(parent.superName);
        }
        return depth;
    }

    private static AbcMetric abc(ClassNode node) {
        long a = 0;
        long b = 0;
        long c = 0;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                int opcode = instruction.getOpcode();
                if (opcode >= Opcodes.ISTORE && opcode <= Opcodes.ASTORE) {
                    a++;
                } else if (opcode >= Opcodes.INVOKEVIRTUAL && opcode <= Opcodes.INVOKEDYNAMIC) {
                    b++;
                } else if (opcode >= Opcodes.IFEQ && opcode <= Opcodes.IF_ACMPNE
                        || opcode == Opcodes.IFNULL || opcode == Opcodes.IFNONNULL
                        || opcode == Opcodes.TABLESWITCH || opcode == Opcodes.LOOKUPSWITCH) {
                    c++;
                }
            }
        }
        return AbcMetric.of(a, b, c);
    }

    private int overriddenMethods(ClassNode node) {
        Set<String> inherited = new HashSet<>();
        for (ClassNode ancestor : ancestors(node)) {
            for (MethodNode method : ancestor.methods) {
                if (canOverride(method) && isVisible(method, ancestor, node)) {
                    inherited.add(signature(method));
                }
            }
        }

        Set<String> bridged = new HashSet<>();
        for (MethodNode bridge : node.methods) {
            if ((bridge.access & Opcodes.ACC_BRIDGE) != 0 && inherited.contains(signature(bridge))) {
                for (AbstractInsnNode instruction : bridge.instructions) {
                    if (instruction instanceof MethodInsnNode call && call.owner.equals(node.name)
                            && call.name.equals(bridge.name)) {
                        bridged.add(call.name + call.desc);
                    }
                }
            }
        }

        int count = 0;
        for (MethodNode method : node.methods) {
            if (canOverride(method)
                    && (inherited.contains(signature(method)) || bridged.contains(method.name + method.desc))) {
                count++;
            }
        }
        return count;
    }

    private List<ClassNode> ancestors(ClassNode node) {
        List<ClassNode> result = new ArrayList<>();
        List<String> parents = new ArrayList<>(node.interfaces);
        parents.add(node.superName);
        for (String parentName : parents) {
            ClassNode parent = classes.get(parentName);
            if (parent != null) {
                result.add(parent);
                result.addAll(ancestors(parent));
            }
        }
        return result;
    }

    private static boolean canOverride(MethodNode method) {
        int excluded = Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE;
        return !method.name.startsWith("<") && (method.access & excluded) == 0;
    }

    private static boolean isVisible(MethodNode method, ClassNode owner, ClassNode heir) {
        boolean packagePrivate = (method.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0;
        return !packagePrivate || packageName(owner).equals(packageName(heir));
    }

    private static String signature(MethodNode method) {
        return method.name + method.desc.substring(0, method.desc.indexOf(')') + 1);
    }

    private static String packageName(ClassNode node) {
        return node.name.contains("/") ? node.name.substring(0, node.name.lastIndexOf('/')) : "";
    }
}
