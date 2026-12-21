package com.insurance.application.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;

/** A company-defined insurance product: the catalogue that customers are issued policies from. */
@Entity
@Table(name = "insurance_products")
public class InsuranceProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 20)
    private com.insurance.application.enums.InsuranceCategory category = com.insurance.application.enums.InsuranceCategory.VEHICLE;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 300)
    private String description;

    @Column(name = "coverage_types", nullable = false, length = 200)
    private String coverageTypes;

    @Column(name = "exclusions", length = 200)
    private String exclusions;

    @Column(name = "deductible", nullable = false)
    private BigDecimal deductible;

    @Column(name = "coverage_limit", nullable = false)
    private BigDecimal coverageLimit;

    @Column(name = "base_premium", nullable = false)
    private BigDecimal basePremium;

    @Column(name = "term_months", nullable = false)
    private int termMonths = 12;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected InsuranceProduct() {
        // required by JPA
    }

    public static InsuranceProduct create() { return new InsuranceProduct(); }

    public Long getId() { return id; }

    public String getCode() { return code; }

    public void setCode(String code) { this.code = code; }

    public com.insurance.application.enums.InsuranceCategory getCategory() { return category; }

    public void setCategory(com.insurance.application.enums.InsuranceCategory category) { this.category = category; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public String getCoverageTypes() { return coverageTypes; }

    public void setCoverageTypes(String coverageTypes) { this.coverageTypes = coverageTypes; }

    public String getExclusions() { return exclusions; }

    public void setExclusions(String exclusions) { this.exclusions = exclusions; }

    public BigDecimal getDeductible() { return deductible; }

    public void setDeductible(BigDecimal deductible) { this.deductible = deductible; }

    public BigDecimal getCoverageLimit() { return coverageLimit; }

    public void setCoverageLimit(BigDecimal coverageLimit) { this.coverageLimit = coverageLimit; }

    public BigDecimal getBasePremium() { return basePremium; }

    public void setBasePremium(BigDecimal basePremium) { this.basePremium = basePremium; }

    public int getTermMonths() { return termMonths; }

    public void setTermMonths(int termMonths) { this.termMonths = termMonths; }

    public boolean isActive() { return active; }

    public void setActive(boolean active) { this.active = active; }
}
