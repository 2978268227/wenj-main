package com.example.cloudfile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

final class TestSupport {
    static final ObjectMapper MAPPER = new ObjectMapper();

    private TestSupport() {
    }

    static String json(Object value) throws Exception {
        return MAPPER.writeValueAsString(value);
    }

    static JsonNode read(MvcResult result) throws Exception {
        return MAPPER.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    static String registerAndLogin(MockMvc mockMvc, String username, String role) throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType("application/json")
                        .content("{\"username\":\"" + username + "\",\"password\":\"pass123456\",\"nickname\":\"" + username + "\",\"role\":\"" + role + "\"}"))
                .andExpect(status().isOk());

        MvcResult login = mockMvc.perform(post("/api/users/login")
                        .contentType("application/json")
                        .content("{\"username\":\"" + username + "\",\"password\":\"pass123456\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return read(login).path("data").path("token").asText();
    }

    static MockMultipartFile filePart(String name, String content) {
        return new MockMultipartFile(
                "file",
                name,
                "text/plain",
                content.getBytes(StandardCharsets.UTF_8)
        );
    }
}
