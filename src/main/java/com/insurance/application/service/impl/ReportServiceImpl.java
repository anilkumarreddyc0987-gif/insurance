package com.insurance.application.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.Views.*;
import com.insurance.application.enums.ClaimStatus;
import com.insurance.application.enums.InteractionCategory;
import com.insurance.application.enums.InteractionStatus;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.repository.ClaimRepository;
import com.insurance.application.repository.InteractionRepository;
import com.insurance.application.service.ReportService;

@Service
public class ReportServiceImpl implements ReportService {

    private final ClaimRepository claims;
    private final InteractionRepository interactions;

    public ReportServiceImpl(ClaimRepository claims, InteractionRepository interactions) {
        this.claims = claims;
        this.interactions = interactions;
    }

    @Override
    @Transactional(readOnly = true)
    public ReportData build(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessRuleException("The start date must not be after the end date.");
        }
        var start = from.atStartOfDay();
        var end = to.plusDays(1).atStartOfDay();

        Map<ClaimStatus, ClaimStatusRow> byStatus = new EnumMap<>(ClaimStatus.class);
        for (ClaimStatus s : ClaimStatus.values()) {
            byStatus.put(s, new ClaimStatusRow(s, 0, BigDecimal.ZERO, BigDecimal.ZERO));
        }
        for (Object[] r : claims.summaryByStatus(start, end)) {
            ClaimStatus s = (ClaimStatus) r[0];
            byStatus.put(s, new ClaimStatusRow(s, (Long) r[1], (BigDecimal) r[2], (BigDecimal) r[3]));
        }

        Map<InteractionCategory, Map<InteractionStatus, Long>> matrix = new EnumMap<>(InteractionCategory.class);
        for (InteractionCategory c : InteractionCategory.values()) {
            matrix.put(c, new EnumMap<>(InteractionStatus.class));
        }
        for (Object[] r : interactions.summaryByCategoryAndStatus(start, end)) {
            matrix.get((InteractionCategory) r[0]).put((InteractionStatus) r[1], (Long) r[2]);
        }
        List<InteractionMatrixRow> rows = new ArrayList<>();
        long totalInteractions = 0;
        for (var e : matrix.entrySet()) {
            long total = e.getValue().values().stream().mapToLong(Long::longValue).sum();
            totalInteractions += total;
            rows.add(new InteractionMatrixRow(e.getKey(), e.getValue(), total));
        }
        List<ClaimStatusRow> claimRows = List.copyOf(byStatus.values());
        long totalClaims = claimRows.stream().mapToLong(ClaimStatusRow::count).sum();
        return new ReportData(from, to, claimRows, rows, totalClaims, totalInteractions);
    }
}
