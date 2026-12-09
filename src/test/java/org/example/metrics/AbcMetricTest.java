package org.example.metrics;

import org.example.metrics.samples.Loop;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AbcMetricTest {

    private static final double DELTA = 1e-9;

    @Test
    void countsEachStoreInstructionAsAssignmentButNotIinc() {
        ClassNode node = TestClasses.generated("sample/Stores", "java/lang/Object");
        addMethod(node, "stores", Opcodes.ACC_PUBLIC,
                new VarInsnNode(Opcodes.ISTORE, 1),
                new VarInsnNode(Opcodes.LSTORE, 2),
                new VarInsnNode(Opcodes.FSTORE, 4),
                new VarInsnNode(Opcodes.DSTORE, 5),
                new VarInsnNode(Opcodes.ASTORE, 7),
                new IincInsnNode(1, 1),
                new VarInsnNode(Opcodes.ILOAD, 1),
                new InsnNode(Opcodes.IASTORE));

        AbcMetric abc = abcOf(node);

        assertEquals(AbcMetric.of(5, 0, 0), abc);
    }

    @Test
    void countsEveryInvocationKindAsBranch() {
        ClassNode node = TestClasses.generated("sample/Calls", "java/lang/Object");
        Handle bootstrap = new Handle(Opcodes.H_INVOKESTATIC, "sample/Calls", "bootstrap", "()V", false);
        addMethod(node, "calls", Opcodes.ACC_PUBLIC,
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "sample/Calls", "a", "()V"),
                new MethodInsnNode(Opcodes.INVOKESTATIC, "sample/Calls", "b", "()V"),
                new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V"),
                new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/lang/Runnable", "run", "()V", true),
                new InvokeDynamicInsnNode("run", "()Ljava/lang/Runnable;", bootstrap));

        assertEquals(AbcMetric.of(0, 5, 0), abcOf(node));
    }

    @Test
    void countsConditionalJumpsAndSwitchesButNotGoto() {
        ClassNode node = TestClasses.generated("sample/Conditions", "java/lang/Object");
        LabelNode target = new LabelNode();
        addMethod(node, "conditions", Opcodes.ACC_PUBLIC,
                new JumpInsnNode(Opcodes.IFEQ, target),
                new JumpInsnNode(Opcodes.IF_ICMPLT, target),
                new JumpInsnNode(Opcodes.IF_ACMPNE, target),
                new JumpInsnNode(Opcodes.IFNULL, target),
                new JumpInsnNode(Opcodes.IFNONNULL, target),
                new JumpInsnNode(Opcodes.GOTO, target),
                new TableSwitchInsnNode(0, 2, target, target, target, target),
                new LookupSwitchInsnNode(target, new int[]{1, 5}, new LabelNode[]{target, target}),
                target,
                new InsnNode(Opcodes.RETURN));

        assertEquals(AbcMetric.of(0, 0, 7), abcOf(node));
    }

    @Test
    void sumsAllMethodsIncludingConstructorsAndStaticInitializer() {
        ClassNode node = TestClasses.generated("sample/Everything", "java/lang/Object");
        addMethod(node, "<init>", Opcodes.ACC_PUBLIC,
                new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V"));
        addMethod(node, "<clinit>", Opcodes.ACC_STATIC,
                new VarInsnNode(Opcodes.ASTORE, 0));
        addMethod(node, "work", Opcodes.ACC_PUBLIC,
                new VarInsnNode(Opcodes.ISTORE, 1),
                new JumpInsnNode(Opcodes.IFNE, new LabelNode()));
        addMethod(node, "pending", Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT);

        AbcMetric abc = abcOf(node);

        assertEquals(AbcMetric.of(2, 1, 1), abc);
        assertEquals(Math.sqrt(6), abc.value(), DELTA);
    }

    @Test
    void projectAbcSumsComponentsOfClasses() {
        ClassNode first = TestClasses.generated("sample/First", "java/lang/Object");
        addMethod(first, "run", Opcodes.ACC_PUBLIC,
                new VarInsnNode(Opcodes.ISTORE, 1),
                new VarInsnNode(Opcodes.ISTORE, 2),
                new VarInsnNode(Opcodes.ISTORE, 3));
        ClassNode second = TestClasses.generated("sample/Second", "java/lang/Object");
        addMethod(second, "run", Opcodes.ACC_PUBLIC,
                new MethodInsnNode(Opcodes.INVOKESTATIC, "sample/First", "run", "()V"),
                new MethodInsnNode(Opcodes.INVOKESTATIC, "sample/First", "run", "()V"),
                new MethodInsnNode(Opcodes.INVOKESTATIC, "sample/First", "run", "()V"),
                new MethodInsnNode(Opcodes.INVOKESTATIC, "sample/First", "run", "()V"));

        AbcMetric project = MetricsCalculator.calculate(List.of(first, second)).project().abc();

        assertEquals(AbcMetric.of(3, 4, 0), project);
        assertEquals(5, project.value(), DELTA);
    }

    @Test
    void ignoresInterfacesInClassAndProjectAbc() {
        ClassNode type = TestClasses.generatedInterface("sample/WithDefault");
        addMethod(type, "run", Opcodes.ACC_PUBLIC,
                new MethodInsnNode(Opcodes.INVOKESTATIC, "sample/Other", "run", "()V"));

        Report result = MetricsCalculator.calculate(List.of(type));

        assertFalse(result.classes().stream().anyMatch(metrics -> metrics.name().equals("sample.WithDefault")));
        assertEquals(AbcMetric.of(0, 0, 0), result.project().abc());
    }

    @Test
    void countsCompiledLoop() {
        ClassNode node = TestClasses.compiled(Loop.class);

        AbcMetric abc = abcOf(node);

        assertEquals(AbcMetric.of(3, 1, 2), abc);
    }

    private static AbcMetric abcOf(ClassNode node) {
        return MetricsCalculator.calculate(List.of(node)).classes().getFirst().abc();
    }

    private static void addMethod(ClassNode node, String name, int access, AbstractInsnNode... code) {
        MethodNode method = new MethodNode(access, name, "()V", null, null);
        InsnList instructions = new InsnList();
        for (AbstractInsnNode instruction : code) {
            instructions.add(instruction);
        }
        method.instructions = instructions;
        node.methods.add(method);
    }
}
