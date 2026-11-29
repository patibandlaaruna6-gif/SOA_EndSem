package com.election.authservice.controller;

import com.election.authservice.dto.AuthResponse;
import com.election.authservice.dto.LoginRequest;
import com.election.authservice.dto.RegisterRequest;
import com.election.authservice.entity.Role;
import com.election.authservice.entity.User;
import com.election.authservice.repository.UserRepository;
import com.election.authservice.service.AuthService;
import com.election.authservice.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testRegisterHappyPath_Returns201() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER);
        when(authService.register(any())).thenReturn("User registered successfully");

        ResponseEntity<String> response = authController.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("User registered successfully", response.getBody());
    }

    @Test
    void testRegisterDuplicateUsername_Returns409() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER);
        when(authService.register(any())).thenThrow(new IllegalArgumentException("Username already exists"));

        ResponseEntity<String> response = authController.register(request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Username already exists", response.getBody());
    }

    @Test
    void testRegisterDuplicateEmail_Returns409() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER);
        when(authService.register(any())).thenThrow(new IllegalArgumentException("Email already exists"));

        ResponseEntity<String> response = authController.register(request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Email already exists", response.getBody());
    }

    @Test
    void testRegisterDuplicateVoterIdNumber_Returns400() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER);
        when(authService.register(any())).thenThrow(new IllegalArgumentException("Voter ID number already registered"));

        ResponseEntity<String> response = authController.register(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Voter ID number already registered", response.getBody());
    }

    @Test
    void testRegisterMissingBlankField_Returns400() {
        RegisterRequest request = new RegisterRequest("", "john@example.com", "secret123", Role.VOTER);
        when(authService.register(any())).thenThrow(new IllegalArgumentException("Username is required"));

        ResponseEntity<String> response = authController.register(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Username is required", response.getBody());
    }

    @Test
    void testRegisterPasswordBelowMinLength_Returns400() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "123", Role.VOTER);
        when(authService.register(any())).thenThrow(new IllegalArgumentException("Password must be at least 6 characters"));

        ResponseEntity<String> response = authController.register(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Password must be at least 6 characters", response.getBody());
    }

    @Test
    void testLoginHappyPath_Returns200WithJwtAndClaims() {
        LoginRequest request = new LoginRequest("john", "secret123");
        AuthResponse authResponse = new AuthResponse("mockedJwtToken", "john", "VOTER", 1L);
        when(authService.login(any())).thenReturn(authResponse);

        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        AuthResponse body = (AuthResponse) response.getBody();
        assertNotNull(body);
        assertEquals("mockedJwtToken", body.getToken());
        assertEquals("john", body.getUsername());
        assertEquals("VOTER", body.getRole());
        assertEquals(1L, body.getUserId());
    }

    @Test
    void testLoginWrongPassword_Returns401WithoutJwtLeak() {
        LoginRequest request = new LoginRequest("john", "wrongpass");
        when(authService.login(any())).thenThrow(new IllegalArgumentException("Invalid username or password"));

        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid username or password", response.getBody());
        assertFalse(response.getBody().toString().contains("Bearer"));
    }

    @Test
    void testLoginUnknownUsername_Returns401GenericMessage() {
        LoginRequest request = new LoginRequest("unknownUser", "secret123");
        when(authService.login(any())).thenThrow(new IllegalArgumentException("Invalid username or password"));

        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid username or password", response.getBody());
    }
}
