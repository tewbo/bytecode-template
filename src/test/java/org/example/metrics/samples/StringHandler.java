package org.example.metrics.samples;

public class StringHandler implements Handler<String>, Comparable<StringHandler> {

    @Override
    public void handle(String value) {
    }

    public void handle(Integer value) {
    }

    @Override
    public int compareTo(StringHandler other) {
        return 0;
    }
}
