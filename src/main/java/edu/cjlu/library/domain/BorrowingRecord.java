package edu.cjlu.library.domain;

import java.time.LocalDate;

public record BorrowingRecord(String id, String memberId, String memberName, String bookId,
                              String bookTitle, LocalDate borrowedOn, LocalDate returnedOn) {
    public boolean isActive() {
        return returnedOn == null;
    }
}
