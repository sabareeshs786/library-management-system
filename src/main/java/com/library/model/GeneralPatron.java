package com.library.model;

public class GeneralPatron extends Patron {

    public GeneralPatron(String id, String name, String email) {
        super(id, name, email);
    }

    @Override
    public PatronType getType() { return PatronType.GENERAL; }

    @Override
    public int getMaxBorrowLimit() { return 5; }

    @Override
    public int getLoanPeriodDays() { return 21; }
}
