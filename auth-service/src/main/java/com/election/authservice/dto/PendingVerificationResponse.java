package com.election.authservice.dto;

import java.time.LocalDateTime;

public class PendingVerificationResponse {
    private Long userId;
    private String username;
    private String voterIdNumber;
    private LocalDateTime createdAt;
    private String voterIdDocumentUrl;
    private String govtIdDocumentUrl;

    public PendingVerificationResponse() {
    }

    public PendingVerificationResponse(Long userId, String username, String voterIdNumber, LocalDateTime createdAt, String voterIdDocumentUrl, String govtIdDocumentUrl) {
        this.userId = userId;
        this.username = username;
        this.voterIdNumber = voterIdNumber;
        this.createdAt = createdAt;
        this.voterIdDocumentUrl = voterIdDocumentUrl;
        this.govtIdDocumentUrl = govtIdDocumentUrl;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getVoterIdNumber() {
        return voterIdNumber;
    }

    public void setVoterIdNumber(String voterIdNumber) {
        this.voterIdNumber = voterIdNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getVoterIdDocumentUrl() {
        return voterIdDocumentUrl;
    }

    public void setVoterIdDocumentUrl(String voterIdDocumentUrl) {
        this.voterIdDocumentUrl = voterIdDocumentUrl;
    }

    public String getGovtIdDocumentUrl() {
        return govtIdDocumentUrl;
    }

    public void setGovtIdDocumentUrl(String govtIdDocumentUrl) {
        this.govtIdDocumentUrl = govtIdDocumentUrl;
    }
}
