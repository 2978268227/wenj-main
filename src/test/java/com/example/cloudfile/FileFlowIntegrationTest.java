package com.example.cloudfile;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class FileFlowIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void uploadListDownloadRenameAndDeleteFile() throws Exception {
        String token = TestSupport.registerAndLogin(mockMvc, "fileuser", "USER");

        MvcResult folderResult = mockMvc.perform(post("/api/folders")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"name\":\"资料\",\"parentId\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("资料"))
                .andReturn();
        long folderId = TestSupport.read(folderResult).path("data").path("id").asLong();

        MvcResult upload = mockMvc.perform(multipart("/api/files/upload")
                        .file(TestSupport.filePart("hello.txt", "hello cloud"))
                        .param("folderId", String.valueOf(folderId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalName").value("hello.txt"))
                .andReturn();
        long fileId = TestSupport.read(upload).path("data").path("id").asLong();

        mockMvc.perform(get("/api/files")
                        .param("folderId", String.valueOf(folderId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.files[0].originalName").value("hello.txt"))
                .andExpect(jsonPath("$.data.folders[0]").doesNotExist());

        mockMvc.perform(get("/api/files/" + fileId + "/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("hello.txt")))
                .andExpect(content().string("hello cloud"));

        mockMvc.perform(put("/api/files/" + fileId + "/rename")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"name\":\"renamed.txt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalName").value("renamed.txt"));

        mockMvc.perform(delete("/api/files/" + fileId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/files")
                        .param("folderId", String.valueOf(folderId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.files[0]").doesNotExist());
    }

    @Test
    void userCannotDownloadAnotherUsersFile() throws Exception {
        String ownerToken = TestSupport.registerAndLogin(mockMvc, "owner", "USER");
        String otherToken = TestSupport.registerAndLogin(mockMvc, "other", "USER");

        MvcResult upload = mockMvc.perform(multipart("/api/files/upload")
                        .file(TestSupport.filePart("private.txt", "secret"))
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn();
        long fileId = TestSupport.read(upload).path("data").path("id").asLong();

        mockMvc.perform(get("/api/files/" + fileId + "/download")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("无权")));
    }
}
