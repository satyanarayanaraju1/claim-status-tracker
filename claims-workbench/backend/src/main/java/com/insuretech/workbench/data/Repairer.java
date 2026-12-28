package com.insuretech.workbench.data;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Repairer {
    @Id
    private String id;
    private String name;

    public String getId() { return id; }
    public String getName() { return name; }
}
