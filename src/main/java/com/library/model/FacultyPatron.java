package com.library.model;

public class FacultyPatron extends Patron {

    public FacultyPatron(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public PatronType getType() { return PatronType.FACULTY; }

    @Override
    public int getMaxBorrowLimit() { return 10; }

    @Override
    public int getLoanPeriodDays() { return 30; }
}
