package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.insurance.application.enums.*;
import jakarta.validation.constraints.*;


public class RemarkForm {

    @NotBlank(message = "Enter a remark")
    @Size(max = 1000)
    private String remark;

    public String getRemark() { return remark; }

    public void setRemark(String remark) { this.remark = remark; }

}
