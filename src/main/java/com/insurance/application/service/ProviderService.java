package com.insurance.application.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.insurance.application.dto.ProviderForm;
import com.insurance.application.dto.ProviderSearchForm;
import com.insurance.application.dto.Views.ProviderView;

public interface ProviderService {

    /** Agents see active providers only; administrators can include inactive ones. */
    Page<ProviderView> search(ProviderSearchForm criteria, boolean includeInactive, Pageable pageable);

    ProviderView get(Long id);

    Long create(ProviderForm form);

    void update(Long id, ProviderForm form);

    void setActive(Long id, boolean active);
}
