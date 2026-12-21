package com.insurance.application.service;

import java.time.LocalDate;

import com.insurance.application.dto.Views.ReportData;

public interface ReportService {

    ReportData build(LocalDate from, LocalDate to);
}
