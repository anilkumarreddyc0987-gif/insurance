package com.insurance.application.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.application.dto.ImportReport;
import com.insurance.application.enums.MasterDataType;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.service.MasterDataService;

/** Master data (customers, vehicles, policies) can only be loaded by an administrator. */
@Controller
@RequestMapping("/admin/master-data")
@PreAuthorize("hasRole('ADMIN')")
public class MasterDataController {

    private final MasterDataService masterData;
    private final com.insurance.application.service.ProductService productService;

    public MasterDataController(MasterDataService masterData, com.insurance.application.service.ProductService productService) {
        this.masterData = masterData;
        this.productService = productService;
    }

    @GetMapping
    public String page(Model model) {
        var products = productService.listAll();
        model.addAttribute("products", products);
        model.addAttribute("typeCount", products.stream().filter(p -> p.active()).map(p -> p.category()).distinct().count());
        model.addAttribute("activePage", "masterdata");
        return "admin/master-data";
    }

    @GetMapping("/templates/{type}.csv")
    public ResponseEntity<byte[]> template(@PathVariable String type) {
        MasterDataType t = parse(type);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(t.slug() + "-template.csv").build().toString())
                .body(masterData.template(t).getBytes(StandardCharsets.UTF_8));
    }

    /** Dry run: reports every problem and saves nothing. */
    @PostMapping("/{type}/validate")
    @ResponseBody
    public ImportReport validate(@PathVariable String type, @RequestParam("file") MultipartFile file) {
        return masterData.process(parse(type), file, false);
    }

    /** Saves all rows in one transaction, or nothing if any row is invalid. */
    @PostMapping("/{type}/import")
    @ResponseBody
    public ImportReport load(@PathVariable String type, @RequestParam("file") MultipartFile file) {
        return masterData.process(parse(type), file, true);
    }

    private static MasterDataType parse(String slug) {
        try {
            return MasterDataType.fromSlug(slug);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("Unknown master data type");
        }
    }
}
