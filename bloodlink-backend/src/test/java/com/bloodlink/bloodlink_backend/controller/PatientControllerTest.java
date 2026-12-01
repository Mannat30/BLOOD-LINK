
package com.bloodlink.bloodlink_backend.controller;

import com.bloodlink.bloodlink_backend.Enum.Role;
import com.bloodlink.bloodlink_backend.dto.PatientRequest;
import com.bloodlink.bloodlink_backend.dto.PatientResponse;
import com.bloodlink.bloodlink_backend.entity.User;
import com.bloodlink.bloodlink_backend.exception.GlobalExceptionHandler;
import com.bloodlink.bloodlink_backend.service.PatientService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PatientControllerTest {

    @Mock
    private PatientService patientService;

    @InjectMocks
    private PatientController patientController;

    private MockMvc mockMvc;

    private UUID userId;

    private User patientUser;

    private LocalValidatorFactoryBean validator;

    // =========================================
    // SETUP
    // =========================================

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();

        patientUser = new User();

        patientUser.setId(userId);
        patientUser.setName("Mannat");
        patientUser.setEmail("mannat@example.com");
        patientUser.setPhoneNumber("9876543210");
        patientUser.setRole(Role.PATIENT);

        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(patientController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setCustomArgumentResolvers(
                        new HandlerMethodArgumentResolver() {

                            @Override
                            public boolean supportsParameter(
                                    MethodParameter parameter) {

                                return parameter.hasParameterAnnotation(
                                        AuthenticationPrincipal.class
                                ) && parameter.getParameterType()
                                        .equals(User.class);
                            }

                            @Override
                            public Object resolveArgument(
                                    MethodParameter parameter,
                                    ModelAndViewContainer mavContainer,
                                    NativeWebRequest webRequest,
                                    WebDataBinderFactory binderFactory) {

                                return patientUser;
                            }
                        }
                )
                .build();
    }

    @AfterEach
    void tearDown() {
        validator.close();
    }

    // =========================================
    // VALID REQUEST JSON
    // =========================================

    private String validRequestJson() {

        return """
                {
                    "bloodGroup": "A_POSITIVE",
                    "gender": "MALE",
                    "dateOfBirth": "2000-01-01",
                    "medicalCondition": "Healthy",
                    "emergencyContactAvailable": true
                }
                """;
    }

    // =========================================
    // INVALID REQUEST JSON
    // =========================================

    private String invalidRequestJson() {

        return """
                {
                    "bloodGroup": null,
                    "gender": null,
                    "dateOfBirth": null,
                    "medicalCondition": "",
                    "emergencyContactAvailable": null
                }
                """;
    }

    // =========================================
    // TEST 1: CREATE PATIENT PROFILE
    // =========================================

    @Test
    void shouldCreatePatientProfile() throws Exception {

        PatientResponse response = mock(PatientResponse.class);

        when(
                patientService.createProfile(
                        eq(userId),
                        any(PatientRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                post("/api/patient/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson())
        ).andExpect(
                status().isOk()
        );

        verify(
                patientService,
                times(1)
        ).createProfile(
                eq(userId),
                any(PatientRequest.class)
        );
    }

    // =========================================
    // TEST 2: GET PATIENT PROFILE
    // =========================================

    @Test
    void shouldGetPatientProfile() throws Exception {

        PatientResponse response = mock(PatientResponse.class);

        when(
                patientService.getProfile(userId)
        ).thenReturn(response);

        mockMvc.perform(
                get("/api/patient/profile")
        ).andExpect(
                status().isOk()
        );

        verify(
                patientService,
                times(1)
        ).getProfile(userId);
    }

    // =========================================
    // TEST 3: UPDATE PATIENT PROFILE
    // =========================================

    @Test
    void shouldUpdatePatientProfile() throws Exception {

        PatientResponse response = mock(PatientResponse.class);

        when(
                patientService.updateProfile(
                        eq(userId),
                        any(PatientRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                put("/api/patient/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson())
        ).andExpect(
                status().isOk()
        );

        verify(
                patientService,
                times(1)
        ).updateProfile(
                eq(userId),
                any(PatientRequest.class)
        );
    }

    // =========================================
    // TEST 4: INVALID CREATE REQUEST
    // =========================================

    @Test
    void shouldRejectInvalidPatientProfile() throws Exception {

        mockMvc.perform(
                post("/api/patient/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequestJson())
        ).andExpect(
                status().isBadRequest()
        );

        verify(
                patientService,
                never()
        ).createProfile(
                any(UUID.class),
                any(PatientRequest.class)
        );
    }

    // =========================================
    // TEST 5: INVALID UPDATE REQUEST
    // =========================================

    @Test
    void shouldRejectInvalidPatientProfileUpdate() throws Exception {

        mockMvc.perform(
                put("/api/patient/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequestJson())
        ).andExpect(
                status().isBadRequest()
        );

        verify(
                patientService,
                never()
        ).updateProfile(
                any(UUID.class),
                any(PatientRequest.class)
        );
    }
}
