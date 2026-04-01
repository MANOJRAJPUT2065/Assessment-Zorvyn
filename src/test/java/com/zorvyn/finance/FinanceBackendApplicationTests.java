package com.zorvyn.finance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=LEGACY",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class FinanceBackendApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void viewerCanReadRecordsButCannotCreateThem() throws Exception {
        String viewerToken = loginAndGetToken("viewer1");

        mockMvc.perform(get("/records")
                        .header("Authorization", bearer(viewerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());

        mockMvc.perform(post("/records")
                        .header("Authorization", bearer(viewerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 25.00,
                                  "type": "EXPENSE",
                                  "category": "Snacks",
                                  "recordDate": "2026-04-01",
                                  "notes": "Forbidden for viewers"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void analystCanAccessDashboardSummary() throws Exception {
        String analystToken = loginAndGetToken("analyst1");

        mockMvc.perform(get("/dashboard/summary")
                        .header("Authorization", bearer(analystToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").exists())
                .andExpect(jsonPath("$.monthlyTrends[0].period").exists());
    }

    @Test
    void adminCanManageRecordsEndToEnd() throws Exception {
        String adminToken = loginAndGetToken("admin1");

        MvcResult createResult = mockMvc.perform(post("/records")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 499.99,
                                  "type": "EXPENSE",
                                  "category": "Software",
                                  "recordDate": "2026-04-02",
                                  "notes": "Annual license"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Long recordId = readJson(createResult).get("id").asLong();

        mockMvc.perform(get("/records")
                        .header("Authorization", bearer(adminToken))
                        .param("category", "Software")
                        .param("type", "EXPENSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Software"));

        mockMvc.perform(patch("/records/{recordId}", recordId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "notes": "Annual software license"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value("Annual software license"));

        mockMvc.perform(delete("/records/{recordId}", recordId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminCanManageUsersAndInactiveUserCannotLogin() throws Exception {
        String adminToken = loginAndGetToken("admin1");

        MvcResult createUserResult = mockMvc.perform(post("/users")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "newanalyst",
                                  "fullName": "Nia Numbers",
                                  "role": "ANALYST",
                                  "active": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Long userId = readJson(createUserResult).get("id").asLong();

        mockMvc.perform(patch("/users/{userId}", userId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "active": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "inactive1"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidDateRangeReturnsBadRequest() throws Exception {
        String adminToken = loginAndGetToken("admin1");

        mockMvc.perform(get("/records")
                        .header("Authorization", bearer(adminToken))
                        .param("startDate", "2026-04-10")
                        .param("endDate", "2026-04-01"))
                .andExpect(status().isBadRequest());
    }

    private String loginAndGetToken(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s"
                                }
                                """.formatted(username)))
                .andExpect(status().isOk())
                .andReturn();

        return readJson(result).get("accessToken").asText();
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
