package org.example.metrics.samples;

public abstract class AbstractShape implements Shape {

    public static void describe() {
    }

    @Override
    public String name() {
        return getClass().getSimpleName();
    }

    protected abstract AbstractShape copy();

    void resize() {
    }

    private void reset() {
    }
}
