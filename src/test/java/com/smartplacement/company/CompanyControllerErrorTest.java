package com.smartplacement.company;

import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartplacement.common.exception.PersistenceConflictExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = CompanyController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({CompanyExceptionHandler.class, PersistenceConflictExceptionHandler.class})
class CompanyControllerErrorTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompanyService companyService;

    @Test
    void constrainedCompanyDeleteReturnsSanitizedConflict() throws Exception {
        doThrow(new DataIntegrityViolationException("internal database constraint detail"))
                .when(companyService)
                .deleteCompany(7L);

        mockMvc.perform(delete("/api/companies/7"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The operation conflicts with existing data"))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("internal database constraint detail"))));
    }
}
