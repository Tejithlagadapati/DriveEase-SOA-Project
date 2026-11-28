package com.driveease.user.controller;

import com.driveease.user.dto.AuthResponse;
import com.driveease.user.dto.LoginRequest;
import com.driveease.user.dto.RegisterRequest;
import com.driveease.user.exception.GlobalExceptionHandler;
import com.driveease.user.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/auth/register - should return 201 Created on valid registration")
    void register_Success() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName("Bob");
        req.setEmail("bob@driveease.com");
        req.setPassword("password123");

        doNothing().when(authService).register(any(RegisterRequest.class));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(content().string("User registered successfully"));

        verify(authService).register(any(RegisterRequest.class));
    }

    @Test
    @DisplayName("POST /api/auth/register - duplicate email returns 400 Bad Request")
    void register_DuplicateEmail_Returns400() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName("Bob");
        req.setEmail("bob@driveease.com");
        req.setPassword("password123");

        doThrow(new IllegalArgumentException("User with this email already exists"))
                .when(authService).register(any(RegisterRequest.class));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("User with this email already exists")));
    }

    @Test
    @DisplayName("POST /api/auth/login - should return 200 OK with AuthResponse")
    void login_Success() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail("bob@driveease.com");
        req.setPassword("password123");

        AuthResponse resp = new AuthResponse("sample-token", 1L, "Bob", "bob@driveease.com", "CUSTOMER");
        when(authService.login(any(LoginRequest.class))).thenReturn(resp);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", is("sample-token")))
                .andExpect(jsonPath("$.userId", is(1)))
                .andExpect(jsonPath("$.name", is("Bob")))
                .andExpect(jsonPath("$.email", is("bob@driveease.com")))
                .andExpect(jsonPath("$.role", is("CUSTOMER")));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    @DisplayName("POST /api/auth/login - invalid credentials return 400 Bad Request")
    void login_InvalidCredentials_Returns400() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail("bob@driveease.com");
        req.setPassword("wrongPassword");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new IllegalArgumentException("Wrong password"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Wrong password")));
    }
}
