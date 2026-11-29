package com.election.authservice.controller;

import com.election.authservice.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminVerificationControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AdminVerificationController adminVerificationController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetDocument_AsAdmin_Returns200AndStreamsPdf() {
        byte[] pdfContent = "%PDF-1.4 Mock Document".getBytes();
        Resource mockResource = new ByteArrayResource(pdfContent);

        when(authService.getDocumentResource(1L, "voterId", "ADMIN")).thenReturn(mockResource);

        ResponseEntity<Resource> response = adminVerificationController.getDocument(1L, "voterId", "ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertNotNull(response.getBody());
        verify(authService).getDocumentResource(1L, "voterId", "ADMIN");
    }

    @Test
    void testGetDocument_AsVoter_Returns403Forbidden() {
        ResponseEntity<Resource> response = adminVerificationController.getDocument(1L, "voterId", "VOTER");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNull(response.getBody());
        verify(authService, never()).getDocumentResource(anyLong(), anyString(), anyString());
    }

    @Test
    void testGetDocument_MissingRole_Returns403Forbidden() {
        ResponseEntity<Resource> response = adminVerificationController.getDocument(1L, "voterId", null);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNull(response.getBody());
        verify(authService, never()).getDocumentResource(anyLong(), anyString(), anyString());
    }

    @Test
    void testGetDocument_NonExistentUserOrFile_Returns404NotFound() {
        when(authService.getDocumentResource(999L, "voterId", "ADMIN"))
                .thenThrow(new IllegalArgumentException("Document not found for user"));

        ResponseEntity<Resource> response = adminVerificationController.getDocument(999L, "voterId", "ADMIN");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void testGetPendingVerifications_AsAdmin_Returns200WithList() {
        when(authService.getPendingVerifications("ADMIN")).thenReturn(java.util.Collections.emptyList());

        ResponseEntity<?> response = adminVerificationController.getPendingVerifications("ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(authService).getPendingVerifications("ADMIN");
    }

    @Test
    void testGetPendingVerifications_AsNonAdmin_Returns403Forbidden() {
        ResponseEntity<?> response = adminVerificationController.getPendingVerifications("VOTER");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(authService, never()).getPendingVerifications(anyString());
    }

    @Test
    void testApproveUser_AsAdmin_Returns200OK() {
        doNothing().when(authService).approveUser(1L, "ADMIN");

        ResponseEntity<?> response = adminVerificationController.approveUser(1L, "ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Account approved", response.getBody());
        verify(authService).approveUser(1L, "ADMIN");
    }

    @Test
    void testApproveUser_AsVoter_Returns403Forbidden() {
        ResponseEntity<?> response = adminVerificationController.approveUser(1L, "VOTER");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(authService, never()).approveUser(anyLong(), anyString());
    }

    @Test
    void testRejectUser_AsAdmin_Returns200OK() {
        doNothing().when(authService).rejectUser(1L, "Invalid ID document", "ADMIN");
        com.election.authservice.dto.RejectRequest request = new com.election.authservice.dto.RejectRequest("Invalid ID document");

        ResponseEntity<?> response = adminVerificationController.rejectUser(1L, request, "ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Account rejected", response.getBody());
        verify(authService).rejectUser(1L, "Invalid ID document", "ADMIN");
    }

    @Test
    void testRejectUser_AsVoter_Returns403Forbidden() {
        com.election.authservice.dto.RejectRequest request = new com.election.authservice.dto.RejectRequest("Invalid ID document");

        ResponseEntity<?> response = adminVerificationController.rejectUser(1L, request, "VOTER");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(authService, never()).rejectUser(anyLong(), anyString(), anyString());
    }
}
