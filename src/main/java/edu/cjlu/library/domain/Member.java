package edu.cjlu.library.domain;

import java.util.Objects;

public final class Member extends LibraryUser {
    public Member(String id, String name) {
        super(id, name);
    }

    @Override
    public String getUserType() {
        return "Member";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Member member
                && Objects.equals(id(), member.id())
                && Objects.equals(name(), member.name());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id(), name());
    }

    @Override
    public String toString() {
        return id() + "  ·  " + name();
    }
}
