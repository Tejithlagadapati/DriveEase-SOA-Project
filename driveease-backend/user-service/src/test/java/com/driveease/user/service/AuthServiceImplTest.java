package com.driveease.user.service;

import com.driveease.user.dto.AuthResponse;
import com.driveease.user.dto.LoginRequest;
import com.driveease.user.dto.RegisterRequest;
import com.driveease.user.entity.User;
import com.driveease.user.entity.UserRole;
import com.driveease.user.repository.UserRepository;
import com.driveease.user.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setName("Jane Doe");
        registerRequest.setEmail("Jane.Doe@Example.com");
        registerRequest.setPassword("securePassword123");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("Jane.Doe@Example.com");
        loginRequest.setPassword("securePassword123");

        sampleUser = new User();
        sampleUser.setId(5L);
        sampleUser.setName("Jane Doe");
        sampleUser.setEmail("jane.doe@example.com");
        sampleUser.setPassword("encodedHash123");
        sampleUser.setRole(UserRole.CUSTOMER);
    }

    // ==========================================
    // 1. User Registration
    // ==========================================

    @Test
    @DisplayName("Should successfully register user with encoded password, lowercase email, and CUSTOMER role")
    void register_Success() {
        when(userRepository.existsByEmail("Jane.Doe@Example.com")).thenReturn(false);
        when(passwordEncoder.encode("securePassword123")).thenReturn("encodedHash123");

        authService.register(registerRequest);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getName()).isEqualTo("Jane Doe");
        assertThat(savedUser.getEmail()).isEqualTo("jane.doe@example.com");
        assertThat(savedUser.getPassword()).isEqualTo("encodedHash123");
        assertThat(savedUser.getRole()).isEqualTo(UserRole.CUSTOMER);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when email already exists")
    void register_DuplicateEmail_ThrowsException() {
        when(userRepository.existsByEmail("Jane.Doe@Example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("User with this email already exists");

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    // ==========================================
    // 2. User Login & Password Encoding
    // ==========================================

    @Test
    @DisplayName("Should login successfully and return AuthResponse with generated JWT token")
    void login_Success() {
        when(userRepository.findByEmail("jane.doe@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("securePassword123", "encodedHash123")).thenReturn(true);
        when(jwtService.generateToken(5L, "jane.doe@example.com", "CUSTOMER")).thenReturn("mock-jwt-token");

        AuthResponse response = authService.login(loginRequest);

        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("mock-jwt-token");
        assertThat(response.getUserId()).isEqualTo(5L);
        assertThat(response.getName()).isEqualTo("Jane Doe");
        assertThat(response.getEmail()).isEqualTo("jane.doe@example.com");
        assertThat(response.getRole()).isEqualTo("CUSTOMER");

        verify(userRepository).findByEmail("jane.doe@example.com");
        verify(passwordEncoder).matches("securePassword123", "encodedHash123");
        verify(jwtService).generateToken(5L, "jane.doe@example.com", "CUSTOMER");
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when email is not found")
    void login_EmailNotFound_ThrowsException() {
        when(userRepository.findByEmail("jane.doe@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid email or password");

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verifyNoInteractions(jwtService);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when password is wrong")
    void login_WrongPassword_ThrowsException() {
        when(userRepository.findByEmail("jane.doe@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("securePassword123", "encodedHash123")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Wrong password");

        verifyNoInteractions(jwtService);
    }
}
