package com.insurance.application.service;

import com.insurance.application.dto.EligibilityForm;
import com.insurance.application.dto.Views.EligibilityOutcome;

public interface EligibilityService {

    EligibilityOutcome check(EligibilityForm form);
}
