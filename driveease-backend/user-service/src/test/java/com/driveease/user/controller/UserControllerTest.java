package com.driveease.user.controller;

import com.driveease.user.entity.User;
import com.driveease.user.entity.UserRole;
import com.driveease.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    private MockMvc mockMvc;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserController userController;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(userController)
                .build();

        sampleUser = new User();
        sampleUser.setId(10L);
        sampleUser.setName("Alice");
        sampleUser.setEmail("alice@driveease.com");
        sampleUser.setRole(UserRole.CUSTOMER);
    }

    @Test
    @DisplayName("GET /api/users/{id} - should return 200 OK when user exists")
    void getUserById_Found_Returns200() throws Exception {
        when(userRepository.findById(10L)).thenReturn(Optional.of(sampleUser));

        mockMvc.perform(get("/api/users/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(10)))
                .andExpect(jsonPath("$.name", is("Alice")))
                .andExpect(jsonPath("$.email", is("alice@driveease.com")))
                .andExpect(jsonPath("$.role", is("CUSTOMER")));

        verify(userRepository).findById(10L);
    }

    @Test
    @DisplayName("GET /api/users/{id} - should return 404 Not Found when user does not exist")
    void getUserById_NotFound_Returns404() throws Exception {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/users/999"))
                .andExpect(status().isNotFound());

        verify(userRepository).findById(999L);
    }
}
