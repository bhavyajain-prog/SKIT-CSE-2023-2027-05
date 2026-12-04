package com.kronos.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kronos.enums.SubjectType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SubjectControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listingSubjectsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/subjects"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void subjectReaderCanListSubjects() throws Exception {
        mockMvc.perform(get("/api/subjects")
                        .with(user("faculty").authorities(() -> "SUBJECT_READ")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void readerCannotCreateSubject() throws Exception {
        mockMvc.perform(post("/api/subjects")
                        .with(user("faculty").authorities(() -> "SUBJECT_READ"))
                        .contentType("application/json")
                        .content(subjectJson("CS101", "Computer Science")))
                .andExpect(status().isForbidden());
    }

    @Test
    void subjectWriterCanCreateUpdateAndDelete() throws Exception {
        String writer = "subject-admin";
        var authorities = new org.springframework.security.core.authority.SimpleGrantedAuthority("SUBJECT_WRITE");
        var readAuthority = new org.springframework.security.core.authority.SimpleGrantedAuthority("SUBJECT_READ");
        String created = mockMvc.perform(post("/api/subjects")
                        .with(user(writer).authorities(authorities, readAuthority))
                        .contentType("application/json")
                        .content(subjectJson("CS101", "Computer Science")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectCode").value("CS101"))
                .andExpect(jsonPath("$.name").value("Computer Science"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(put("/api/subjects/{id}", id)
                        .with(user(writer).authorities(authorities, readAuthority))
                        .contentType("application/json")
                        .content(subjectJson("CS101A", "Computer Science II")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectCode").value("CS101A"))
                .andExpect(jsonPath("$.name").value("Computer Science II"));

        mockMvc.perform(get("/api/subjects/{id}", id)
                        .with(user(writer).authorities(authorities, readAuthority)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectCode").value("CS101A"));

        mockMvc.perform(delete("/api/subjects/{id}", id)
                        .with(user(writer).authorities(authorities, readAuthority)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/subjects/{id}", id)
                        .with(user(writer).authorities(authorities, readAuthority)))
                .andExpect(status().isNotFound());
    }

    private String subjectJson(String code, String name) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "subjectCode", code,
                "name", name,
                "weight", 3,
                "slotDuration", 2,
                "subjectType", SubjectType.values()[0]));
    }
}