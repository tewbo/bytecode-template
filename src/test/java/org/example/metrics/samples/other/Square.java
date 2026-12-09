package org.example.metrics.samples.other;

import org.example.metrics.samples.AbstractShape;

public class Square extends AbstractShape {

    @Override
    public double area() {
        return 1;
    }

    @Override
    protected Square copy() {
        return new Square();
    }

    void resize() {
    }
}
