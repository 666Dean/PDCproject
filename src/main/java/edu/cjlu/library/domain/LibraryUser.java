package edu.cjlu.library.domain;

public abstract class LibraryUser {
    private final String id;
    private final String name;

    protected LibraryUser(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public abstract String getUserType();

    public final String getSummary() {
        return getUserType() + " " + id + "  ·  " + name;
    }
}
