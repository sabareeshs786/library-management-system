package com.library.model;

import com.library.util.Validation;

public class Branch {

    private final String id;
    private String name;
    private String address;

    public Branch(String id, String name, String address) {
        this.id = Validation.requireText(id, "id");
        setName(name);
        setAddress(address);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }

    public void setName(String name) { this.name = Validation.requireText(name, "name"); }
    public void setAddress(String address) { this.address = Validation.requireText(address, "address"); }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
