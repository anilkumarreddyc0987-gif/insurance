package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;

/** Customer search: which field to search and the search term. */
public class CustomerSearchForm {

    private String field;

    @Size(max = 100)
    private String term;

    public String getField() { return field; }

    public void setField(String field) { this.field = field; }

    public String getTerm() { return term; }

    public void setTerm(String term) { this.term = term; }

}
