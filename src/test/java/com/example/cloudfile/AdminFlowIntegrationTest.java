package com.example.cloudfile;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AdminFlowIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void adminCanViewUsersFilesAndStorageUsage() throws Exception {
        String adminToken = TestSupport.registerAndLogin(mockMvc, "admin", "ADMIN");
        String userToken = TestSupport.registerAndLogin(mockMvc, "normal", "USER");

        mockMvc.perform(multipart("/api/files/upload")
                        .file(TestSupport.filePart("admin-check.txt", "admin visible"))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(2)));

        mockMvc.perform(get("/api/admin/files")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].originalName").value("admin-check.txt"));

        mockMvc.perform(get("/api/admin/storage")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalFileCount").value(1))
                .andExpect(jsonPath("$.data.totalUsedBytes").value(13));
    }

    @Test
    void normalUserCannotUseAdminEndpoints() throws Exception {
        String token = TestSupport.registerAndLogin(mockMvc, "notadmin", "USER");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
