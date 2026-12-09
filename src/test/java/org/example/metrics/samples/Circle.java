package org.example.metrics.samples;

public class Circle extends AbstractShape {

    private final double radius;

    public Circle(double radius) {
        this.radius = radius;
    }

    public static void describe() {
    }

    @Override
    public double area() {
        return Math.PI * radius * radius;
    }

    public double area(int scale) {
        return area() * scale;
    }

    @Override
    public String name() {
        return "circle";
    }

    @Override
    protected Circle copy() {
        return new Circle(radius);
    }

    @Override
    void resize() {
    }

    public void reset() {
    }

    @Override
    public String toString() {
        return name();
    }
}
