package com.insuretech.claims.claim;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Adjuster {
    @Id
    private String id;
    private String name;

    protected Adjuster() {
    }

    public String getId() { return id; }
    public String getName() { return name; }
}
