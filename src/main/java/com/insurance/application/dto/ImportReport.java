package com.insurance.application.dto;

import java.util.List;

/** Outcome of validating or importing a master data file. */
public record ImportReport(String type, boolean committed, int totalRows, int validRows, int created,
                           int updated, int unchanged, List<RowError> errors, List<String> headers,
                           List<List<String>> preview, List<String> actions) {

    public record RowError(int row, String message) { }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }
}
