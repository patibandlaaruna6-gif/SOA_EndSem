package com.election.authservice.service;

import com.election.authservice.dto.AuthResponse;
import com.election.authservice.dto.LoginRequest;
import com.election.authservice.dto.RegisterRequest;
import com.election.authservice.entity.AccountStatus;
import com.election.authservice.entity.Role;
import com.election.authservice.entity.User;
import com.election.authservice.repository.UserRepository;
import com.election.authservice.util.JwtUtil;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class AuthService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final String SECURE_UPLOAD_BASE_DIR = "secure-uploads/";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public String register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required");
        }
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
        if (request.getVoterIdNumber() == null || request.getVoterIdNumber().trim().isEmpty()) {
            throw new IllegalArgumentException("Voter ID number is required");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (userRepository.existsByVoterIdNumber(request.getVoterIdNumber().trim())) {
            throw new IllegalArgumentException("Voter ID number already registered");
        }

        MultipartFile voterIdDoc = request.getVoterIdDocument();
        MultipartFile govtIdDoc = request.getGovtIdDocument();

        if (voterIdDoc == null || voterIdDoc.isEmpty()) {
            throw new IllegalArgumentException("Voter ID document is required");
        }
        if (govtIdDoc == null || govtIdDoc.isEmpty()) {
            throw new IllegalArgumentException("Govt ID document is required");
        }

        validatePdfFile(voterIdDoc, "Voter ID document");
        validatePdfFile(govtIdDoc, "Govt ID document");

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.VOTER);
        user.setVoterIdNumber(request.getVoterIdNumber().trim());
        user.setAccountStatus(AccountStatus.PENDING_VERIFICATION);

        // Save user first to obtain assigned database ID
        User savedUser = userRepository.save(user);
        if (savedUser != null) {
            user = savedUser;
        }

        String voterIdPath = saveSecureFile(voterIdDoc, user.getId(), "voter-id");
        String govtIdPath = saveSecureFile(govtIdDoc, user.getId(), "govt-id");

        user.setVoterIdDocumentPath(voterIdPath);
        user.setGovtIdDocumentPath(govtIdPath);

        userRepository.save(user);
        return "User registered successfully";
    }

    private void validatePdfFile(MultipartFile file, String label) {
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(label + " file size exceeds 5MB limit");
        }

        String contentType = file.getContentType();
        boolean isValidMime = contentType != null && contentType.equalsIgnoreCase("application/pdf");

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read " + label + " file content");
        }

        boolean hasPdfHeader = bytes.length >= 4 && new String(bytes, 0, 4).startsWith("%PDF");

        if (!isValidMime || !hasPdfHeader) {
            throw new IllegalArgumentException("Only PDF documents are allowed for " + label);
        }
    }

    private String saveSecureFile(MultipartFile file, Long userId, String docType) {
        try {
            String sanitizedDocType = docType.replaceAll("[^a-zA-Z0-9_-]", "");
            Long safeUserId = userId != null ? userId : System.currentTimeMillis();
            Path userDir = Paths.get(SECURE_UPLOAD_BASE_DIR, String.valueOf(safeUserId));
            if (!Files.exists(userDir)) {
                Files.createDirectories(userDir);
            }

            // Server-side sanitized filename: {userId}-{docType}-{uuid}.pdf
            String filename = safeUserId + "-" + sanitizedDocType + "-" + UUID.randomUUID() + ".pdf";
            Path filePath = userDir.resolve(filename).normalize();

            Files.write(filePath, file.getBytes());
            return filePath.toString();
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not save uploaded document securely: " + e.getMessage());
        }
    }

    public Resource getDocumentResource(Long targetUserId, String docType, String userRole) {
        if (userRole == null || !"ADMIN".equalsIgnoreCase(userRole.trim())) {
            throw new SecurityException("Forbidden: Admin access required");
        }

        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        String filePath;
        if ("voterId".equalsIgnoreCase(docType) || "voter-id".equalsIgnoreCase(docType)) {
            filePath = user.getVoterIdDocumentPath();
        } else if ("govtId".equalsIgnoreCase(docType) || "govt-id".equalsIgnoreCase(docType)) {
            filePath = user.getGovtIdDocumentPath();
        } else {
            throw new IllegalArgumentException("Invalid document type: " + docType);
        }

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Document not found for user");
        }

        Path path = Paths.get(filePath).normalize();
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("File not found on disk");
        }

        try {
            byte[] fileBytes = Files.readAllBytes(path);
            return new ByteArrayResource(fileBytes);
        } catch (IOException e) {
            throw new IllegalArgumentException("Error reading document file: " + e.getMessage());
        }
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Invalid username or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid username or password");
        }

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return new AuthResponse(token, user.getUsername(), user.getRole().name(), user.getId());
    }

    public java.util.List<com.election.authservice.dto.PendingVerificationResponse> getPendingVerifications(String userRole) {
        if (userRole == null || !"ADMIN".equalsIgnoreCase(userRole.trim())) {
            throw new SecurityException("Forbidden: Admin access required");
        }

        java.util.List<User> pendingUsers = userRepository.findByAccountStatus(AccountStatus.PENDING_VERIFICATION);
        return pendingUsers.stream().map(user -> new com.election.authservice.dto.PendingVerificationResponse(
                user.getId(),
                user.getUsername(),
                user.getVoterIdNumber(),
                user.getCreatedAt(),
                "/admin/verification/" + user.getId() + "/document/voterId",
                "/admin/verification/" + user.getId() + "/document/govtId"
        )).collect(java.util.stream.Collectors.toList());
    }

    public void approveUser(Long userId, String userRole) {
        if (userRole == null || !"ADMIN".equalsIgnoreCase(userRole.trim())) {
            throw new SecurityException("Forbidden: Admin access required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setAccountStatus(AccountStatus.VERIFIED);
        user.setRejectionReason(null);
        userRepository.save(user);
    }

    public void rejectUser(Long userId, String reason, String userRole) {
        if (userRole == null || !"ADMIN".equalsIgnoreCase(userRole.trim())) {
            throw new SecurityException("Forbidden: Admin access required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setAccountStatus(AccountStatus.REJECTED);
        user.setRejectionReason(reason);
        userRepository.save(user);
    }

    public com.election.authservice.dto.UserProfileResponse getUserProfile(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        return new com.election.authservice.dto.UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.getAccountStatus(),
                user.getVoterIdNumber(),
                user.getRejectionReason()
        );
    }
}
