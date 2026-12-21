package com.insurance.application.service;

import org.springframework.web.multipart.MultipartFile;

import com.insurance.application.dto.ImportReport;
import com.insurance.application.enums.MasterDataType;

/** Administrator-only bulk loading of customers, vehicles and policies from CSV files. */
public interface MasterDataService {

    /** Header row plus one fictional example row, for the downloadable template. */
    String template(MasterDataType type);

    /**
     * Validates the file. With {@code commit} true and no errors, saves every row in one transaction;
     * with any error nothing is saved.
     */
    ImportReport process(MasterDataType type, MultipartFile file, boolean commit);
}
