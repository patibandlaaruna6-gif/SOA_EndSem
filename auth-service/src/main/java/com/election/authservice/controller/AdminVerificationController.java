package com.election.authservice.controller;

import com.election.authservice.service.AuthService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/verification")
public class AdminVerificationController {

    private final AuthService authService;

    public AdminVerificationController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/{userId}/document/{docType}")
    public ResponseEntity<Resource> getDocument(
            @PathVariable Long userId,
            @PathVariable String docType,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            if (role == null || !"ADMIN".equalsIgnoreCase(role.trim())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            Resource documentResource = authService.getDocumentResource(userId, docType, role);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + docType + ".pdf\"")
                    .body(documentResource);

        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/pending")
    public ResponseEntity<?> getPendingVerifications(
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            if (role == null || !"ADMIN".equalsIgnoreCase(role.trim())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            java.util.List<com.election.authservice.dto.PendingVerificationResponse> list = authService.getPendingVerifications(role);
            return ResponseEntity.ok(list);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @org.springframework.web.bind.annotation.PostMapping("/{userId}/approve")
    public ResponseEntity<?> approveUser(
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            if (role == null || !"ADMIN".equalsIgnoreCase(role.trim())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            authService.approveUser(userId, role);
            return ResponseEntity.ok("Account approved");
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @org.springframework.web.bind.annotation.PostMapping("/{userId}/reject")
    public ResponseEntity<?> rejectUser(
            @PathVariable Long userId,
            @org.springframework.web.bind.annotation.RequestBody(required = false) com.election.authservice.dto.RejectRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            if (role == null || !"ADMIN".equalsIgnoreCase(role.trim())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            String reason = request != null ? request.getReason() : null;
            authService.rejectUser(userId, reason, role);
            return ResponseEntity.ok("Account rejected");
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
