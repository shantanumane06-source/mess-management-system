package com.smartmess;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartmess.entity.User;
import com.smartmess.entity.enums.Role;
import com.smartmess.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiSecurityAndControllerTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ObjectMapper objectMapper;

    @BeforeEach
    void setupUsers() {
        if (!userRepository.existsByUsername("owner")) {
            User owner = new User();
            owner.setUsername("owner");
            owner.setFullName("Test Owner");
            owner.setPasswordHash(passwordEncoder.encode("owner123"));
            owner.setRole(Role.OWNER);
            owner.setActive(true);
            userRepository.save(owner);
        }
        if (!userRepository.existsByUsername("staff")) {
            User staff = new User();
            staff.setUsername("staff");
            staff.setFullName("Test Staff");
            staff.setPasswordHash(passwordEncoder.encode("staff123"));
            staff.setRole(Role.STAFF);
            staff.setActive(true);
            userRepository.save(staff);
        }
    }

    @Test
    void securityAndEndpointsWorkAsExpected() throws Exception {
        // Health endpoint is open
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));

        // Protected endpoint without token is rejected
        mockMvc.perform(get("/api/customers"))
            .andExpect(status().isForbidden());

        // Owner login
        String ownerRes = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"owner\",\"password\":\"owner123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("OWNER"))
            .andReturn().getResponse().getContentAsString();
        String ownerToken = objectMapper.readTree(ownerRes).get("token").asText();

        // Owner can access dashboard & settings
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + ownerToken))
            .andExpect(status().isOk());
        mockMvc.perform(get("/api/settings").header("Authorization", "Bearer " + ownerToken))
            .andExpect(status().isOk());

        // Staff login
        String staffRes = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"staff\",\"password\":\"staff123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("STAFF"))
            .andReturn().getResponse().getContentAsString();
        JsonNode staffJson = objectMapper.readTree(staffRes);
        String staffToken = staffJson.get("token").asText();

        // Staff can access daily attendance but NOT owner-only settings
        mockMvc.perform(get("/api/attendance/daily").header("Authorization", "Bearer " + staffToken))
            .andExpect(status().isOk());
        mockMvc.perform(get("/api/settings").header("Authorization", "Bearer " + staffToken))
            .andExpect(status().isForbidden());

        // Public self-registration creates a STAFF account and returns a valid JWT
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"New Member\",\"username\":\"newuser\",\"email\":\"new@mess.in\",\"password\":\"secret123\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.username").value("newuser"))
            .andExpect(jsonPath("$.role").value("STAFF"))
            .andExpect(jsonPath("$.token").isNotEmpty());

        // Duplicate username on registration returns 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Dup Member\",\"username\":\"newuser\",\"password\":\"secret123\"}"))
            .andExpect(status().isConflict());
    }
}
