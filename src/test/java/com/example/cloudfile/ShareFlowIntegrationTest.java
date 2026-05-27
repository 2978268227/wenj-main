package com.example.cloudfile;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ShareFlowIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void shareRequiresExtractionCodeAndCanBeCancelled() throws Exception {
        String token = TestSupport.registerAndLogin(mockMvc, "shareuser", "USER");
        MvcResult upload = mockMvc.perform(multipart("/api/files/upload")
                        .file(TestSupport.filePart("share.txt", "shared data"))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long fileId = TestSupport.read(upload).path("data").path("id").asLong();

        MvcResult share = mockMvc.perform(post("/api/shares")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"fileId\":" + fileId + ",\"extractionCode\":\"2468\",\"expireTime\":\"" + LocalDateTime.now().plusDays(1) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shareUrl", containsString("/share/")))
                .andReturn();
        String tokenValue = TestSupport.read(share).path("data").path("shareToken").asText();
        long shareId = TestSupport.read(share).path("data").path("id").asLong();

        mockMvc.perform(get("/api/public/shares/" + tokenValue + "/download")
                        .param("code", "0000"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("提取码")));

        mockMvc.perform(get("/api/public/shares/" + tokenValue + "/download")
                        .param("code", "2468"))
                .andExpect(status().isOk())
                .andExpect(content().string("shared data"));

        mockMvc.perform(delete("/api/shares/" + shareId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/shares/" + tokenValue + "/download")
                        .param("code", "2468"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.message", containsString("已取消")));
    }

    @Test
    void expiredShareCannotDownload() throws Exception {
        String token = TestSupport.registerAndLogin(mockMvc, "expireduser", "USER");
        MvcResult upload = mockMvc.perform(multipart("/api/files/upload")
                        .file(TestSupport.filePart("old.txt", "old data"))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long fileId = TestSupport.read(upload).path("data").path("id").asLong();

        MvcResult share = mockMvc.perform(post("/api/shares")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"fileId\":" + fileId + ",\"extractionCode\":\"1357\",\"expireTime\":\"" + LocalDateTime.now().minusDays(1) + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String tokenValue = TestSupport.read(share).path("data").path("shareToken").asText();

        mockMvc.perform(get("/api/public/shares/" + tokenValue + "/download")
                        .param("code", "1357"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.message", containsString("已过期")));
    }
}
