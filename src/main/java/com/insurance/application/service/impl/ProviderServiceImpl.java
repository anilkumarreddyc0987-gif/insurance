package com.insurance.application.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.ProviderForm;
import com.insurance.application.dto.ProviderSearchForm;
import com.insurance.application.dto.Views.ProviderView;
import com.insurance.application.entity.Provider;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.repository.ProviderRepository;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.ProviderService;

import jakarta.persistence.criteria.Predicate;

@Service
public class ProviderServiceImpl implements ProviderService {

    private final ProviderRepository providers;
    private final AuditService audit;

    public ProviderServiceImpl(ProviderRepository providers, AuditService audit) {
        this.providers = providers;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProviderView> search(ProviderSearchForm c, boolean includeInactive, Pageable pageable) {
        Specification<Provider> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (!includeInactive) {
                p.add(cb.isTrue(root.get("active")));
            }
            if (has(c.getCity())) {
                p.add(cb.like(cb.lower(root.get("city")), like(c.getCity())));
            }
            if (has(c.getPostalCode())) {
                p.add(cb.like(cb.lower(cb.function("replace", String.class, root.get("postalCode"), cb.literal(" "), cb.literal(""))),
                        like(c.getPostalCode().replace(" ", ""))));
            }
            if (has(c.getLocation())) {
                String pattern = like(c.getLocation());
                p.add(cb.or(cb.like(cb.lower(root.get("addressLine")), pattern), cb.like(cb.lower(root.get("city")), pattern),
                        cb.like(cb.lower(root.get("name")), pattern)));
            }
            if (c.getCategory() != null) {
                p.add(cb.equal(root.get("category"), c.getCategory()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("city", "name"));
        return providers.findAll(spec, sorted).map(Mappers::provider);
    }

    @Override
    @Transactional(readOnly = true)
    public ProviderView get(Long id) {
        return Mappers.provider(find(id));
    }

    @Override
    @Transactional
    public Long create(ProviderForm form) {
        Provider p = Provider.create();
        apply(p, form);
        p.setActive(true);
        providers.save(p);
        audit.log("PROVIDER_CREATED", "Provider", p.getId(), p.getName());
        return p.getId();
    }

    @Override
    @Transactional
    public void update(Long id, ProviderForm form) {
        Provider p = find(id);
        apply(p, form);
        audit.log("PROVIDER_UPDATED", "Provider", id, p.getName());
    }

    @Override
    @Transactional
    public void setActive(Long id, boolean active) {
        Provider p = find(id);
        p.setActive(active);
        audit.log(active ? "PROVIDER_ACTIVATED" : "PROVIDER_DEACTIVATED", "Provider", id, p.getName());
    }

    private Provider find(Long id) {
        return providers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Provider not found"));
    }

    private static void apply(Provider p, ProviderForm f) {
        p.setName(f.getName().trim());
        p.setCategory(f.getCategory());
        p.setAddressLine(f.getAddressLine().trim());
        p.setCity(f.getCity().trim());
        p.setPostalCode(f.getPostalCode().trim().toUpperCase(Locale.ROOT));
        p.setPhone(f.getPhone().trim());
        p.setEmail(f.getEmail() == null || f.getEmail().isBlank() ? null : f.getEmail().trim());
        p.setWorkingHours(f.getWorkingHours().trim());
        p.setInNetwork(f.isInNetwork());
    }

    private static boolean has(String s) {
        return s != null && !s.isBlank();
    }

    private static String like(String term) {
        return "%" + term.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
