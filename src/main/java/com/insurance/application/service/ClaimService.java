package com.insurance.application.service;

import java.time.LocalDate;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.application.dto.*;
import com.insurance.application.dto.Views.ClaimDetail;
import com.insurance.application.dto.Views.ClaimSummary;

public interface ClaimService {

    Page<ClaimSummary> search(ClaimSearchForm criteria, Pageable pageable);

    ClaimDetail getDetail(Long id);

    Long register(ClaimForm form);

    void changeStatus(Long claimId, ClaimStatusForm form);

    void addRemark(Long claimId, String remark);

    void assign(Long claimId, Long assigneeId);

    void uploadDocument(Long claimId, MultipartFile file);

    DocumentDownload loadDocument(Long claimId, Long documentId);

    String exportCsv(LocalDate from, LocalDate to);

    record DocumentDownload(Resource resource, String filename, String contentType) { }
}
