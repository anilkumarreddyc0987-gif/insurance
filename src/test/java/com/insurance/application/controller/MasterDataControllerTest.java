package com.insurance.application.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.insurance.application.config.SecurityConfig;
import com.insurance.application.dto.ImportReport;
import com.insurance.application.enums.MasterDataType;
import com.insurance.application.service.MasterDataService;
import com.insurance.application.service.ProductService;

/** Only an administrator may load master data. */
@WebMvcTest(MasterDataController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class MasterDataControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private MasterDataService masterData;
    @MockitoBean
    private ProductService productService;

    private final MockMultipartFile csv = new MockMultipartFile("file", "p.csv", "text/csv", "a,b\n1,2\n".getBytes());

    @Test
    @WithMockUser(roles = {"AGENT", "SUPERVISOR"})
    @DisplayName("Agents and supervisors cannot open, download from or upload to the master data page")
    void nonAdminsRefused() throws Exception {
        mockMvc.perform(get("/admin/master-data")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/master-data/templates/policies.csv")).andExpect(status().isForbidden());
        mockMvc.perform(multipart("/admin/master-data/policies/import").file(csv).with(csrf())).andExpect(status().isForbidden());
        verify(masterData, never()).process(any(), any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("The administrator page renders and the template downloads as CSV")
    void adminPageAndTemplate() throws Exception {
        when(masterData.template(MasterDataType.POLICIES)).thenReturn("policy_number\n");
        mockMvc.perform(get("/admin/master-data")).andExpect(status().isOk()).andExpect(view().name("admin/master-data"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Drag and drop")));
        mockMvc.perform(get("/admin/master-data/templates/policies.csv")).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("policies-template.csv")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Validate is a dry run; import commits")
    void validateThenImport() throws Exception {
        ImportReport r = new ImportReport("policies", false, 1, 1, 1, 0, 0, List.of(), List.of("a"), List.of(List.of("1")), List.of("NEW"));
        when(masterData.process(eq(MasterDataType.POLICIES), any(), eq(false))).thenReturn(r);
        mockMvc.perform(multipart("/admin/master-data/policies/validate").file(csv).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(1));
        mockMvc.perform(multipart("/admin/master-data/policies/import").file(csv).with(csrf()));
        verify(masterData).process(eq(MasterDataType.POLICIES), any(), eq(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("An unknown data type is a 404")
    void unknownType() throws Exception {
        mockMvc.perform(multipart("/admin/master-data/widgets/validate").file(csv).with(csrf())).andExpect(status().isNotFound());
    }
}
