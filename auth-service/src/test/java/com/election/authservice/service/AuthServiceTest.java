package com.election.authservice.service;

import com.election.authservice.dto.AuthResponse;
import com.election.authservice.dto.LoginRequest;
import com.election.authservice.dto.RegisterRequest;
import com.election.authservice.entity.AccountStatus;
import com.election.authservice.entity.Role;
import com.election.authservice.entity.User;
import com.election.authservice.repository.UserRepository;
import com.election.authservice.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    private MockMultipartFile validPdfVoterIdDoc;
    private MockMultipartFile validPdfGovtIdDoc;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        byte[] pdfContent = "%PDF-1.4 Mock PDF Document Content".getBytes();
        validPdfVoterIdDoc = new MockMultipartFile("voterIdDocument", "voter_id.pdf", "application/pdf", pdfContent);
        validPdfGovtIdDoc = new MockMultipartFile("govtIdDocument", "govt_id.pdf", "application/pdf", pdfContent);
    }

    @Test
    void testRegisterSuccess_ValidPdfDocuments() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER, "VOTER123456", validPdfVoterIdDoc, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(userRepository.existsByVoterIdNumber("VOTER123456")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashedPassword123");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            if (u.getId() == null) {
                u.setId(1L);
            }
            return u;
        });

        String result = authService.register(request);

        assertEquals("User registered successfully", result);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("john", savedUser.getUsername());
        assertEquals("john@example.com", savedUser.getEmail());
        assertEquals(Role.VOTER, savedUser.getRole());
        assertEquals("VOTER123456", savedUser.getVoterIdNumber());
        assertEquals(AccountStatus.PENDING_VERIFICATION, savedUser.getAccountStatus());
        assertNotNull(savedUser.getVoterIdDocumentPath());
        assertNotNull(savedUser.getGovtIdDocumentPath());
    }

    @Test
    void testRegisterWithForgedAdminRole_AlwaysProducesVoterAccount() {
        // Even if the client sends Role.ADMIN in the request body, registration MUST produce Role.VOTER
        RegisterRequest request = new RegisterRequest("hacker", "hacker@example.com", "secret123", Role.ADMIN, "VOTER999999", validPdfVoterIdDoc, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("hacker")).thenReturn(false);
        when(userRepository.existsByEmail("hacker@example.com")).thenReturn(false);
        when(userRepository.existsByVoterIdNumber("VOTER999999")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashedPassword123");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            if (u.getId() == null) {
                u.setId(2L);
            }
            return u;
        });

        String result = authService.register(request);

        assertEquals("User registered successfully", result);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("hacker", savedUser.getUsername());
        assertEquals(Role.VOTER, savedUser.getRole(), "Client-supplied ADMIN role must be overridden to VOTER");
        assertNotEquals(Role.ADMIN, savedUser.getRole());
    }

    @Test
    void testRegisterDuplicateVoterIdNumber_ThrowsIllegalArgumentException() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER, "VOTER123456", validPdfVoterIdDoc, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(userRepository.existsByVoterIdNumber("VOTER123456")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertEquals("Voter ID number already registered", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterNonPdfDocumentUpload_ThrowsIllegalArgumentException() {
        MockMultipartFile txtFile = new MockMultipartFile("voterIdDocument", "id.txt", "text/plain", "invalid content".getBytes());
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER, "VOTER123456", txtFile, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(userRepository.existsByVoterIdNumber("VOTER123456")).thenReturn(false);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertTrue(exception.getMessage().contains("Only PDF documents are allowed"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterOversizedDocumentUpload_ThrowsIllegalArgumentException() {
        byte[] oversizedBytes = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy("%PDF-1.4".getBytes(), 0, oversizedBytes, 0, 8);
        MockMultipartFile largePdf = new MockMultipartFile("voterIdDocument", "large.pdf", "application/pdf", oversizedBytes);

        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER, "VOTER123456", largePdf, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(userRepository.existsByVoterIdNumber("VOTER123456")).thenReturn(false);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertTrue(exception.getMessage().contains("file size exceeds 5MB limit"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterDuplicateUsername() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER, "VOTER123456", validPdfVoterIdDoc, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("john")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertEquals("Username already exists", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void testRegisterDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("john", "john@example.com", "secret123", Role.VOTER, "VOTER123456", validPdfVoterIdDoc, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertEquals("Email already exists", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void testLoginSuccess_PendingVerificationUser_Succeeds() {
        LoginRequest request = new LoginRequest("john", "secret123");
        User user = new User(1L, "john", "john@example.com", "hashedPassword123", Role.VOTER, "VOTER123456", AccountStatus.PENDING_VERIFICATION, "path/voter.pdf", "path/govt.pdf");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashedPassword123")).thenReturn(true);
        when(jwtUtil.generateToken("john", "VOTER", 1L)).thenReturn("mockedJwtToken");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mockedJwtToken", response.getToken());
        assertEquals("john", response.getUsername());
        assertEquals("VOTER", response.getRole());
        assertEquals(1L, response.getUserId());
    }

    @Test
    void testGetDocumentResource_VoterRole_ThrowsSecurityException() {
        SecurityException exception = assertThrows(SecurityException.class, () -> {
            authService.getDocumentResource(1L, "voterId", "VOTER");
        });

        assertTrue(exception.getMessage().contains("Admin access required"));
    }

    @Test
    void testGetDocumentResource_AdminRole_UserNotFound_ThrowsIllegalArgumentException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.getDocumentResource(999L, "voterId", "ADMIN");
        });

        assertEquals("User not found", exception.getMessage());
    }

    @Test
    void testLoginWrongPassword() {
        LoginRequest request = new LoginRequest("john", "wrongpass");
        User user = new User(1L, "john", "john@example.com", "hashedPassword123", Role.VOTER);

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.login(request);
        });

        assertEquals("Invalid username or password", exception.getMessage());
    }

    @Test
    void testApproveUser_Success() {
        User user = new User(1L, "john", "john@example.com", "hashedPassword123", Role.VOTER, "VOTER123456", AccountStatus.PENDING_VERIFICATION, "path/voter.pdf", "path/govt.pdf");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        authService.approveUser(1L, "ADMIN");

        assertEquals(AccountStatus.VERIFIED, user.getAccountStatus());
        assertNull(user.getRejectionReason());
        verify(userRepository).save(user);
    }

    @Test
    void testRejectUser_Success_RetainsVoterIdNumberInDatabase() {
        User user = new User(1L, "john", "john@example.com", "hashedPassword123", Role.VOTER, "VOTER123456", AccountStatus.PENDING_VERIFICATION, "path/voter.pdf", "path/govt.pdf");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        authService.rejectUser(1L, "Illegible Voter ID PDF document", "ADMIN");

        assertEquals(AccountStatus.REJECTED, user.getAccountStatus());
        assertEquals("Illegible Voter ID PDF document", user.getRejectionReason());
        assertEquals("VOTER123456", user.getVoterIdNumber());
        verify(userRepository).save(user);
    }

    @Test
    void testRejectedUserVoterIdNumber_BlocksNewRegistrationWithSameVoterId() {
        // Once a user is rejected, their voterIdNumber stays bound in the DB
        RegisterRequest request = new RegisterRequest("newjohn", "newjohn@example.com", "secret123", Role.VOTER, "VOTER123456", validPdfVoterIdDoc, validPdfGovtIdDoc);

        when(userRepository.existsByUsername("newjohn")).thenReturn(false);
        when(userRepository.existsByEmail("newjohn@example.com")).thenReturn(false);
        when(userRepository.existsByVoterIdNumber("VOTER123456")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(request);
        });

        assertEquals("Voter ID number already registered", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void testGetUserProfile_Success() {
        User user = new User(1L, "john", "john@example.com", "hashedPassword123", Role.VOTER, "VOTER123456", AccountStatus.REJECTED, "path/voter.pdf", "path/govt.pdf");
        user.setRejectionReason("Document unreadable");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        com.election.authservice.dto.UserProfileResponse profile = authService.getUserProfile(1L);

        assertEquals(1L, profile.getId());
        assertEquals("john", profile.getUsername());
        assertEquals(AccountStatus.REJECTED, profile.getAccountStatus());
        assertEquals("Document unreadable", profile.getRejectionReason());
        assertEquals("VOTER123456", profile.getVoterIdNumber());
    }

    @Test
    void testGetPendingVerifications_Success() {
        User user = new User(1L, "john", "john@example.com", "hashedPassword123", Role.VOTER, "VOTER123456", AccountStatus.PENDING_VERIFICATION, "path/voter.pdf", "path/govt.pdf");
        when(userRepository.findByAccountStatus(AccountStatus.PENDING_VERIFICATION)).thenReturn(java.util.List.of(user));

        java.util.List<com.election.authservice.dto.PendingVerificationResponse> list = authService.getPendingVerifications("ADMIN");

        assertEquals(1, list.size());
        assertEquals(1L, list.get(0).getUserId());
        assertEquals("john", list.get(0).getUsername());
        assertEquals("/admin/verification/1/document/voterId", list.get(0).getVoterIdDocumentUrl());
    }
}
