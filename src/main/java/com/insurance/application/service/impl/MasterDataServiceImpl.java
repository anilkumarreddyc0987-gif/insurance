package com.insurance.application.service.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.application.dto.CustomerForm;
import com.insurance.application.dto.ImportReport;
import com.insurance.application.dto.ImportReport.RowError;
import com.insurance.application.dto.PolicyForm;
import com.insurance.application.dto.VehicleForm;
import com.insurance.application.entity.Customer;
import com.insurance.application.entity.Policy;
import com.insurance.application.entity.Vehicle;
import com.insurance.application.enums.MasterDataType;
import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.enums.ServiceType;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.entity.InsuranceProduct;
import com.insurance.application.enums.InsuranceCategory;
import com.insurance.application.repository.CustomerRepository;
import com.insurance.application.repository.InsuranceProductRepository;
import com.insurance.application.repository.PolicyRepository;
import com.insurance.application.repository.VehicleRepository;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.CustomerService;
import com.insurance.application.service.MasterDataService;
import com.insurance.application.service.PolicyService;
import com.insurance.application.util.CsvReader;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

@Service
public class MasterDataServiceImpl implements MasterDataService {

    static final int MAX_ROWS = 2000;
    static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final int PREVIEW_ROWS = 8;
    private static final String NEW = "NEW";
    private static final String UPDATE = "UPDATE";
    private static final String UNCHANGED = "UNCHANGED";
    private static final java.util.regex.Pattern NUMBER = java.util.regex.Pattern.compile("^[A-Za-z0-9-]{3,20}$");

    private static final Map<MasterDataType, List<String>> COLUMNS = Map.of(
            MasterDataType.PRODUCTS, List.of("code", "category", "name", "description", "coverage_types", "exclusions",
                    "deductible", "coverage_limit", "base_premium", "term_months", "active"),
            MasterDataType.CUSTOMERS, List.of("customer_number", "first_name", "last_name", "mobile", "email",
                    "address_line", "city", "postal_code"),
            MasterDataType.VEHICLES, List.of("customer_number", "registration_number", "make", "model",
                    "manufacture_year", "colour"),
            MasterDataType.POLICIES, List.of("policy_number", "customer_number", "status", "start_date", "expiry_date",
                    "premium_amount", "payment_status", "coverage_types", "exclusions", "deductible",
                    "coverage_limit", "vehicle_registrations"));
    private static final Map<MasterDataType, Set<String>> REQUIRED = Map.of(
            MasterDataType.PRODUCTS, Set.of("code", "category", "name", "coverage_types", "deductible",
                    "coverage_limit", "base_premium"),
            MasterDataType.CUSTOMERS, Set.of("first_name", "last_name", "mobile", "email", "address_line", "city", "postal_code"),
            MasterDataType.VEHICLES, Set.of("customer_number", "registration_number", "make", "model", "manufacture_year"),
            MasterDataType.POLICIES, Set.of("customer_number", "start_date", "expiry_date", "premium_amount",
                    "payment_status", "coverage_types", "deductible", "coverage_limit", "vehicle_registrations"));

    private final Validator validator;
    private final CustomerRepository customers;
    private final VehicleRepository vehicles;
    private final PolicyRepository policies;
    private final InsuranceProductRepository productRepo;
    private final CustomerService customerService;
    private final PolicyService policyService;
    private final AuditService audit;

    public MasterDataServiceImpl(Validator validator, CustomerRepository customers, VehicleRepository vehicles,
                                 PolicyRepository policies, InsuranceProductRepository productRepo,
                                 CustomerService customerService, PolicyService policyService, AuditService audit) {
        this.productRepo = productRepo;
        this.validator = validator;
        this.customers = customers;
        this.vehicles = vehicles;
        this.policies = policies;
        this.customerService = customerService;
        this.policyService = policyService;
        this.audit = audit;
    }

    @Override
    public String template(MasterDataType type) {
        String example = switch (type) {
            case PRODUCTS -> "MOTOR-GOLD,VEHICLE,Motor Gold,Example product description,ACCIDENT_REPAIR|THEFT|TOWING,WINDSCREEN,250.00,25000.00,700.00,12,true";
            case CUSTOMERS -> "CUST-5001,Example,Person,07700 900500,example.person@example.com,1 Example Street,Leeds,LS1 1AA";
            case VEHICLES -> "CUST-5001,ZZ21 ABC,Ford,Focus,2021,Blue";
            case POLICIES -> "POL-7001,CUST-5001,ACTIVE,2026-01-01,2026-12-31,640.00,PAID,"
                    + "ACCIDENT_REPAIR|THEFT|TOWING,WINDSCREEN,250.00,20000.00,ZZ21 ABC";
        };
        return String.join(",", COLUMNS.get(type)) + "\n" + example + "\n";
    }

    @Override
    @Transactional
    public ImportReport process(MasterDataType type, MultipartFile file, boolean commit) {
        List<List<String>> rows = read(file);
        List<String> headers = rows.get(0).stream().map(h -> h.trim().toLowerCase(Locale.ROOT).replace("\uFEFF", "")).toList();
        List<String> missing = REQUIRED.get(type).stream().filter(c -> !headers.contains(c)).sorted().toList();
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("The file is missing required column(s): " + String.join(", ", missing)
                    + ". Download the template to see the expected columns.");
        }
        List<Map<String, String>> data = new ArrayList<>();
        for (List<String> raw : rows.subList(1, rows.size())) {
            Map<String, String> m = new LinkedHashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                m.put(headers.get(i), i < raw.size() ? raw.get(i).trim() : "");
            }
            data.add(m);
        }
        if (data.isEmpty()) {
            throw new BusinessRuleException("The file has a header row but no data rows.");
        }
        if (data.size() > MAX_ROWS) {
            throw new BusinessRuleException("The file has more than " + MAX_ROWS + " rows. Split it into smaller files.");
        }

        List<RowError> errors = new ArrayList<>();
        List<Runnable> writes = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<String> actions = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            int rowNumber = i + 2; // row 1 is the header
            Map<String, String> r = data.get(i);
            String action;
            try {
                action = switch (type) {
                    case PRODUCTS -> productRow(rowNumber, r, seen, errors, writes);
                    case CUSTOMERS -> customerRow(rowNumber, r, seen, errors, writes);
                    case VEHICLES -> vehicleRow(rowNumber, r, seen, errors, writes);
                    case POLICIES -> policyRow(rowNumber, r, seen, errors, writes);
                };
            } catch (IllegalArgumentException | BusinessRuleException e) {
                errors.add(new RowError(rowNumber, e.getMessage()));
                action = null;
            }
            actions.add(action == null ? "ERROR" : action);
        }

        int bad = (int) errors.stream().map(RowError::row).distinct().count();
        int valid = data.size() - bad;
        int created = (int) actions.stream().filter(NEW::equals).count();
        int updated = (int) actions.stream().filter(UPDATE::equals).count();
        int unchanged = (int) actions.stream().filter(UNCHANGED::equals).count();
        boolean committed = false;
        if (commit && errors.isEmpty()) {
            writes.forEach(Runnable::run); // one transaction: any failure rolls everything back
            committed = true;
            audit.log("MASTER_DATA_IMPORTED", type.name(), null,
                    created + " created, " + updated + " updated, " + unchanged + " unchanged");
        } else if (!commit) {
            audit.log("MASTER_DATA_VALIDATED", type.name(), null, data.size() + " rows, " + bad + " with errors");
        }
        List<List<String>> preview = data.stream().limit(PREVIEW_ROWS)
                .map(m -> COLUMNS.get(type).stream().map(c -> m.getOrDefault(c, "")).toList()).toList();
        return new ImportReport(type.slug(), committed, data.size(), valid, created, updated, unchanged, errors,
                COLUMNS.get(type), preview, actions.stream().limit(PREVIEW_ROWS).toList());
    }

    // ---------------------------------------------------------------- insurance products

    private String productRow(int row, Map<String, String> r, Set<String> seen, List<RowError> errors, List<Runnable> writes) {
        List<String> problems = new ArrayList<>();
        String code = r.get("code") == null ? "" : r.get("code").trim().toUpperCase(Locale.ROOT);
        if (!code.matches("^[A-Z0-9-]{3,30}$")) {
            problems.add("Code must be 3 to 30 letters, digits or hyphens");
        } else if (!seen.add("pr:" + code)) {
            problems.add("Code " + code + " appears more than once in the file");
        }
        InsuranceCategory category = null;
        BigDecimal deductible = null, limit = null, premium = null;
        int term = 12;
        boolean active = true;
        String cover = null, excluded = null;
        try {
            category = parseEnum(InsuranceCategory.class, r.get("category"), "Category");
            deductible = money(r.get("deductible"), "Deductible");
            limit = money(r.get("coverage_limit"), "Coverage limit");
            premium = money(r.get("base_premium"), "Base premium");
            if (blankToNull(r.get("term_months")) != null) {
                try {
                    term = Integer.parseInt(r.get("term_months").trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Term months must be a whole number");
                }
            }
            if (blankToNull(r.get("active")) != null) {
                String a = r.get("active").trim().toLowerCase(Locale.ROOT);
                if (!a.equals("true") && !a.equals("false")) {
                    throw new IllegalArgumentException("Active must be true or false");
                }
                active = a.equals("true");
            }
            cover = benefits(category, r.get("coverage_types"), "Coverage types");
            excluded = benefits(category, r.get("exclusions"), "Exclusions");
            if (cover == null) {
                throw new IllegalArgumentException("At least one type of cover is required");
            }
        } catch (IllegalArgumentException e) {
            problems.add(e.getMessage());
        }
        if (blankToNull(r.get("name")) == null || r.get("name").length() > 100) {
            problems.add("Name is required (100 characters or fewer)");
        }
        if (deductible != null && deductible.signum() < 0) {
            problems.add("Deductible cannot be negative");
        }
        if (limit != null && limit.signum() <= 0) {
            problems.add("Coverage limit must be greater than zero");
        }
        if (premium != null && premium.signum() <= 0) {
            problems.add("Base premium must be greater than zero");
        }
        if (term < 1 || term > 60) {
            problems.add("Term must be between 1 and 60 months");
        }
        String description = blankToNull(r.get("description"));
        if (description != null && description.length() > 300) {
            problems.add("Description must be 300 characters or fewer");
        }
        if (!problems.isEmpty()) {
            errors.add(new RowError(row, String.join("; ", problems)));
            return null;
        }
        InsuranceProduct existing = productRepo.findByCodeIgnoreCase(code).orElse(null);
        InsuranceProduct target = existing != null ? existing : InsuranceProduct.create();
        boolean changed = existing == null
                || existing.getCategory() != category || !existing.getName().equals(r.get("name").trim())
                || !java.util.Objects.equals(existing.getDescription(), description)
                || !existing.getCoverageTypes().equals(cover) || !java.util.Objects.equals(existing.getExclusions(), excluded)
                || existing.getDeductible().compareTo(deductible) != 0 || existing.getCoverageLimit().compareTo(limit) != 0
                || existing.getBasePremium().compareTo(premium) != 0 || existing.getTermMonths() != term
                || existing.isActive() != active;
        if (!changed) {
            return UNCHANGED;
        }
        InsuranceCategory cat = category;
        BigDecimal ded = deductible, lim = limit, prem = premium;
        int months = term;
        boolean isActive = active;
        String cov = cover, exc = excluded;
        String nm = r.get("name").trim();
        writes.add(() -> {
            target.setCode(code);
            target.setCategory(cat);
            target.setName(nm);
            target.setDescription(description);
            target.setCoverageTypes(cov);
            target.setExclusions(exc);
            target.setDeductible(ded);
            target.setCoverageLimit(lim);
            target.setBasePremium(prem);
            target.setTermMonths(months);
            target.setActive(isActive);
            productRepo.save(target);
        });
        return existing == null ? NEW : UPDATE;
    }

    /** Vehicle products use the fixed vehicle cover codes; other insurance types accept free-text benefit codes. */
    private static String benefits(InsuranceCategory category, String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        List<String> out = new ArrayList<>();
        for (String token : raw.split("\\|")) {
            String t = token.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
            if (t.isEmpty()) {
                continue;
            }
            if (category.isRequiresVehicle()) {
                parseEnum(ServiceType.class, t, label);
            } else if (!t.matches("^[A-Z0-9_]{2,40}$")) {
                throw new IllegalArgumentException(label + ": use letters, digits and underscores only (" + token.trim() + ")");
            }
            if (!out.contains(t)) {
                out.add(t);
            }
        }
        return out.isEmpty() ? null : String.join(",", out);
    }

    // ---------------------------------------------------------------- customers

    private String customerRow(int row, Map<String, String> r, Set<String> seen, List<RowError> errors, List<Runnable> writes) {
        CustomerForm f = new CustomerForm();
        f.setFirstName(r.get("first_name"));
        f.setLastName(r.get("last_name"));
        f.setMobile(r.get("mobile"));
        f.setEmail(r.get("email"));
        f.setAddressLine(r.get("address_line"));
        f.setCity(r.get("city"));
        f.setPostalCode(r.get("postal_code"));
        List<String> problems = new ArrayList<>(violations(f));

        String number = blankToNull(r.get("customer_number"));
        if (number != null) {
            if (!NUMBER.matcher(number).matches()) {
                problems.add("Customer number must be 3 to 20 letters, digits or hyphens");
            } else if (!seen.add("c:" + number.toLowerCase(Locale.ROOT)) ) {
                problems.add("Customer number " + number + " appears more than once in the file");
            } else if (customers.findByCustomerNumberIgnoreCase(number).isPresent()) {
                problems.add("Customer number " + number + " already exists");
            }
        }
        String email = f.getEmail() == null ? "" : f.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!email.isEmpty()) {
            if (!seen.add("e:" + email)) {
                problems.add("Email appears more than once in the file");
            } else if (customers.existsByEmailIgnoreCase(email)) {
                problems.add("A customer with this email already exists");
            }
        }
        if (!problems.isEmpty()) {
            errors.add(new RowError(row, String.join("; ", problems)));
            return null;
        }
        writes.add(() -> customerService.create(f, number));
        return NEW;
    }

    // ---------------------------------------------------------------- vehicles

    private String vehicleRow(int row, Map<String, String> r, Set<String> seen, List<RowError> errors, List<Runnable> writes) {
        List<String> problems = new ArrayList<>();
        VehicleForm f = new VehicleForm();
        f.setRegistrationNumber(r.get("registration_number"));
        f.setMake(r.get("make"));
        f.setModel(r.get("model"));
        f.setColour(r.get("colour"));
        try {
            f.setManufactureYear(Integer.valueOf(r.get("manufacture_year")));
        } catch (NumberFormatException e) {
            problems.add("Manufacture year must be a whole number");
        }
        problems.addAll(violations(f));

        String number = r.get("customer_number");
        Customer customer = customers.findByCustomerNumberIgnoreCase(number).orElse(null);
        if (customer == null) {
            problems.add("Customer " + number + " was not found. Import customers first");
        }
        String reg = normaliseRegistration(r.get("registration_number"));
        if (!reg.isEmpty()) {
            if (!seen.add("v:" + reg)) {
                problems.add("Registration appears more than once in the file");
            } else if (vehicles.existsByRegistrationNumberIgnoreCase(reg)) {
                problems.add("Registration " + reg + " already exists");
            }
        }
        if (!problems.isEmpty()) {
            errors.add(new RowError(row, String.join("; ", problems)));
            return null;
        }
        Long customerId = customer.getId();
        writes.add(() -> customerService.addVehicle(customerId, f));
        return NEW;
    }

    // ---------------------------------------------------------------- policies

    private String policyRow(int row, Map<String, String> r, Set<String> seen, List<RowError> errors, List<Runnable> writes) {
        List<String> problems = new ArrayList<>();
        PolicyForm f = new PolicyForm();
        try {
            f.setStartDate(date(r.get("start_date"), "Start date"));
            f.setExpiryDate(date(r.get("expiry_date"), "Expiry date"));
            f.setPremiumAmount(money(r.get("premium_amount"), "Premium"));
            f.setDeductible(money(r.get("deductible"), "Deductible"));
            f.setCoverageLimit(money(r.get("coverage_limit"), "Coverage limit"));
            f.setPaymentStatus(parseEnum(PaymentStatus.class, r.get("payment_status"), "Payment status"));
            String status = blankToNull(r.get("status"));
            f.setStatus(status == null ? PolicyStatus.ACTIVE : parseEnum(PolicyStatus.class, status, "Status"));
            f.setCoverageTypes(services(r.get("coverage_types"), "Coverage types"));
            f.setExclusions(services(r.get("exclusions"), "Exclusions"));
        } catch (IllegalArgumentException e) {
            problems.add(e.getMessage());
        }

        String customerNumber = r.get("customer_number");
        Customer customer = customers.findByCustomerNumberIgnoreCase(customerNumber).orElse(null);
        if (customer == null) {
            problems.add("Customer " + customerNumber + " was not found. Import customers first");
        }
        List<Long> vehicleIds = new ArrayList<>();
        for (String raw : r.getOrDefault("vehicle_registrations", "").split("\\|")) {
            String reg = normaliseRegistration(raw);
            if (reg.isEmpty()) {
                continue;
            }
            Vehicle v = vehicles.findByRegistrationNumberIgnoreCase(reg).orElse(null);
            if (v == null) {
                problems.add("Vehicle " + reg + " was not found. Import vehicles first");
            } else if (customer != null && !v.getCustomer().getId().equals(customer.getId())) {
                problems.add("Vehicle " + reg + " belongs to a different customer");
            } else {
                vehicleIds.add(v.getId());
            }
        }
        f.setVehicleIds(vehicleIds);
        problems.addAll(violations(f));
        if (f.getStartDate() != null && f.getExpiryDate() != null && f.getCoverageTypes() != null) {
            try {
                PolicyServiceImpl.checkRules(f);
            } catch (BusinessRuleException e) {
                problems.add(e.getMessage());
            }
        }
        String number = blankToNull(r.get("policy_number"));
        Policy existing = null;
        if (number != null) {
            if (!NUMBER.matcher(number).matches()) {
                problems.add("Policy number must be 3 to 20 letters, digits or hyphens");
            } else if (!seen.add("p:" + number.toLowerCase(Locale.ROOT))) {
                problems.add("Policy number " + number + " appears more than once in the file");
            } else {
                existing = policies.findByPolicyNumberIgnoreCase(number).orElse(null);
                if (existing != null && customer != null && !existing.getCustomer().getId().equals(customer.getId())) {
                    problems.add("Policy " + number + " already exists for a different customer");
                }
            }
        } else if (customer != null && f.getStartDate() != null && f.getExpiryDate() != null && problems.isEmpty()) {
            // No number: treat a policy with the same customer, dates and vehicles as the same policy.
            Set<Long> wanted = new HashSet<>(vehicleIds);
            existing = policies.findByCustomerIdAndStartDateAndExpiryDate(customer.getId(), f.getStartDate(), f.getExpiryDate())
                    .stream().filter(p -> vehicleIdsOf(p).equals(wanted)).findFirst().orElse(null);
            if (existing != null && !seen.add("p:" + existing.getId())) {
                problems.add("This policy appears more than once in the file");
            }
        }
        if (!problems.isEmpty()) {
            errors.add(new RowError(row, String.join("; ", problems)));
            return null;
        }
        Long customerId = customer.getId();
        if (existing == null) {
            writes.add(() -> policyService.create(customerId, f, number));
            return NEW;
        }
        if (!differs(existing, f)) {
            return UNCHANGED;
        }
        Long policyId = existing.getId();
        writes.add(() -> policyService.update(policyId, f));
        return UPDATE;
    }

    private static Set<Long> vehicleIdsOf(Policy p) {
        return p.getVehicles().stream().map(Vehicle::getId).collect(Collectors.toSet());
    }

    /** True when any term in the file differs from what is stored. */
    private static boolean differs(Policy p, PolicyForm f) {
        Set<ServiceType> excluded = new HashSet<>(f.getExclusions() == null ? List.of() : f.getExclusions());
        return p.getStatus() != f.getStatus()
                || !p.getStartDate().equals(f.getStartDate())
                || !p.getExpiryDate().equals(f.getExpiryDate())
                || p.getPremiumAmount().compareTo(f.getPremiumAmount()) != 0
                || p.getPaymentStatus() != f.getPaymentStatus()
                || !Mappers.services(p.getCoverageTypes()).equals(new HashSet<>(f.getCoverageTypes()))
                || !Mappers.services(p.getExclusions()).equals(excluded)
                || p.getDeductible().compareTo(f.getDeductible()) != 0
                || p.getCoverageLimit().compareTo(f.getCoverageLimit()) != 0
                || !vehicleIdsOf(p).equals(new HashSet<>(f.getVehicleIds()));
    }

    // ---------------------------------------------------------------- helpers

    private List<List<String>> read(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose a CSV file to upload.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".csv")) {
            throw new BusinessRuleException("Only .csv files are accepted. Export your spreadsheet as CSV (UTF-8).");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessRuleException("The file is larger than 2 MB. Split it into smaller files.");
        }
        try {
            String text = new String(file.getBytes(), StandardCharsets.UTF_8);
            if (text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
            List<List<String>> rows = CsvReader.parse(text);
            if (rows.isEmpty()) {
                throw new BusinessRuleException("The file is empty.");
            }
            return rows;
        } catch (IOException e) {
            throw new BusinessRuleException("The file could not be read.");
        }
    }

    private <T> List<String> violations(T form) {
        return validator.validate(form).stream().map(ConstraintViolation::getMessage).sorted().collect(Collectors.toList());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String normaliseRegistration(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static LocalDate date(String s, String label) {
        try {
            return LocalDate.parse(s == null ? "" : s.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(label + " must be a date in the form YYYY-MM-DD");
        }
    }

    private static BigDecimal money(String s, String label) {
        try {
            return new BigDecimal(s == null ? "" : s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a number");
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String s, String label) {
        try {
            return Enum.valueOf(type, s == null ? "" : s.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(label + " must be one of "
                    + java.util.Arrays.stream(type.getEnumConstants()).map(Enum::name).collect(Collectors.joining(", ")));
        }
    }

    private static List<ServiceType> services(String s, String label) {
        List<ServiceType> list = new ArrayList<>();
        if (s == null || s.isBlank()) {
            return list;
        }
        for (String token : s.split("\\|")) {
            if (!token.isBlank()) {
                list.add(parseEnum(ServiceType.class, token, label));
            }
        }
        return list;
    }
}
