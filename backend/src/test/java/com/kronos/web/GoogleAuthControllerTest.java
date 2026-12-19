package com.kronos.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kronos.persistence.entity.RoleEntity;
import com.kronos.persistence.entity.UserEntity;
import com.kronos.persistence.repository.RoleRepository;
import com.kronos.persistence.repository.UserRepository;
import com.kronos.security.GoogleIdentity;
import com.kronos.security.GoogleTokenVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GoogleAuthControllerTest {

    private static final String EMAIL = "google.user@kronos.test";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private FilterChainProxy springSecurityFilterChain;
    @Autowired
    private UserRepository users;
    @Autowired
    private RoleRepository roles;
    @Autowired
    private PasswordEncoder encoder;

    @MockitoBean
    private GoogleTokenVerifier verifier;

    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mockMvc;
    private UserEntity user;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(springSecurityFilterChain)
                .build();

        RoleEntity role = roles.save(new RoleEntity("GOOGLE_TEST_ROLE"));
        user = new UserEntity();
        user.setEmail(EMAIL);
        user.setFullName("Google User");
        user.setPassword(encoder.encode("not-used-for-google"));
        user.getRoles().add(role);
        users.saveAndFlush(user);
    }

    private ResultActions googleLogin(String idToken) throws Exception {
        return mockMvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("idToken", idToken))));
    }

    @Test
    void validGoogleTokenReturnsOurTokens() throws Exception {
        when(verifier.verify("good-token")).thenReturn(new GoogleIdentity(EMAIL, "Google User", "sub-1"));

        googleLogin("good-token")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void returnedAccessTokenWorksOnProtectedUrls() throws Exception {
        when(verifier.verify("good-token")).thenReturn(new GoogleIdentity(EMAIL, "Google User", "sub-1"));
        String body = googleLogin("good-token").andReturn().getResponse().getContentAsString();
        JsonNode tokens = json.readTree(body);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokens.get("accessToken").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_GOOGLE_TEST_ROLE"));
    }

    @Test
    void googleEmailWithoutAnAccountReturns401() throws Exception {
        when(verifier.verify("good-token")).thenReturn(new GoogleIdentity("stranger@kronos.test", "Stranger", "sub-9"));

        googleLogin("good-token")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void invalidGoogleTokenReturns401() throws Exception {
        when(verifier.verify("bad-token")).thenThrow(new BadCredentialsException("bad"));

        googleLogin("bad-token").andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAccountReturns401() throws Exception {
        user.setEnabled(false);
        users.saveAndFlush(user);
        when(verifier.verify("good-token")).thenReturn(new GoogleIdentity(EMAIL, "Google User", "sub-1"));

        googleLogin("good-token").andExpect(status().isUnauthorized());
    }

    @Test
    void blankTokenReturns400() throws Exception {
        googleLogin("").andExpect(status().isBadRequest());
    }
}
