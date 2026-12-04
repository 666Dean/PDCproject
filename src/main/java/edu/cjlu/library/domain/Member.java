package edu.cjlu.library.domain;

public record Member(String id, String name) {
    @Override
    public String toString() {
        return id + "  ·  " + name;
    }
}
