
package com.bloodlink.bloodlink_backend.config;

import com.bloodlink.bloodlink_backend.security.CustomUserDetailsService;
import com.bloodlink.bloodlink_backend.security.GoogleOAuth2FailureHandler;
import com.bloodlink.bloodlink_backend.security.GoogleOAuth2SuccessHandler;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Mock security dependencies

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @MockBean
    private GoogleOAuth2SuccessHandler googleOAuth2SuccessHandler;

    @MockBean
    private GoogleOAuth2FailureHandler googleOAuth2FailureHandler;

    // Test 1: Protected endpoint

    @Test
    void shouldProtectNormalEndpoints() throws Exception {

        mockMvc.perform(
                get("/api/blood-request")
        ).andExpect(
                status().isUnauthorized()
        );
    }

    // Test 2: OAuth2 authorization endpoint

    @Test
    void shouldAllowOAuth2AuthorizationEndpoint() throws Exception {

        mockMvc.perform(
                get("/oauth2/authorization/google")
        ).andExpect(
                status().is3xxRedirection()
        );
    }

    // Test 3: Password encoder should exist

    @Test
    void shouldProvidePasswordEncoder() {

        assertNotNull(passwordEncoder);

        String rawPassword = "Password@123";

        String encodedPassword =
                passwordEncoder.encode(rawPassword);

        assertTrue(
                passwordEncoder.matches(
                        rawPassword,
                        encodedPassword
                )
        );
    }

    // Test 4: Password should not be stored as plain text

    @Test
    void shouldEncodePassword() {

        String rawPassword = "Password@123";

        String encodedPassword =
                passwordEncoder.encode(rawPassword);

        assertNotNull(encodedPassword);

        assertTrue(
                !rawPassword.equals(encodedPassword)
        );
    }
}
