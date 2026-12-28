package com.insuretech.workbench.data;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Policy {
    @Id
    private String number;
    private String product;
    private BigDecimal sumInsured;
    private String currency;
    private LocalDate validFrom;
    private LocalDate validTo;

    public String getNumber() { return number; }
    public String getProduct() { return product; }
    public BigDecimal getSumInsured() { return sumInsured; }
    public String getCurrency() { return currency; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidTo() { return validTo; }
}
