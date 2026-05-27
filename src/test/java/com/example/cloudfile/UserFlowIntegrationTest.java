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

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class UserFlowIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerLoginAndUpdateProfile() throws Exception {
        MvcResult register = mockMvc.perform(post("/api/users/register")
                        .contentType("application/json")
                        .content("{\"username\":\"alice\",\"password\":\"pass123456\",\"nickname\":\"Alice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("alice"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andReturn();

        JsonNode createdUser = TestSupport.read(register).path("data");
        org.junit.jupiter.api.Assertions.assertNotEquals("pass123456", createdUser.path("passwordHash").asText());

        mockMvc.perform(post("/api/users/register")
                        .contentType("application/json")
                        .content("{\"username\":\"alice\",\"password\":\"pass123456\",\"nickname\":\"Alice2\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("已存在")));

        MvcResult login = mockMvc.perform(post("/api/users/login")
                        .contentType("application/json")
                        .content("{\"username\":\"alice\",\"password\":\"pass123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token", not("")))
                .andReturn();
        String token = TestSupport.read(login).path("data").path("token").asText();

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"nickname\":\"Alice Cloud\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("Alice Cloud"));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("Alice Cloud"))
                .andExpect(jsonPath("$.data.role").value("USER"));
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType("application/json")
                        .content("{\"username\":\"bob\",\"password\":\"pass123456\",\"nickname\":\"Bob\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users/login")
                        .contentType("application/json")
                        .content("{\"username\":\"bob\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("账号密码错误")));
    }
}
