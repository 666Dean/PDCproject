package edu.cjlu.library.domain;

public record Book(String id, String title, String author, int totalCopies, int availableCopies) {
}
