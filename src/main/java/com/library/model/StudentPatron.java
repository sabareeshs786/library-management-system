package com.library.model;

public class StudentPatron extends Patron {

    public StudentPatron(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public PatronType getType() { return PatronType.STUDENT; }

    @Override
    public int getMaxBorrowLimit() { return 3; }

    @Override
    public int getLoanPeriodDays() { return 14; }
}
