package com.election.authservice.dto;

import com.election.authservice.entity.AccountStatus;
import com.election.authservice.entity.Role;

public class UserProfileResponse {
    private Long id;
    private String username;
    private String email;
    private Role role;
    private AccountStatus accountStatus;
    private String voterIdNumber;
    private String rejectionReason;

    public UserProfileResponse() {
    }

    public UserProfileResponse(Long id, String username, String email, Role role, AccountStatus accountStatus, String voterIdNumber, String rejectionReason) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
        this.accountStatus = accountStatus;
        this.voterIdNumber = voterIdNumber;
        this.rejectionReason = rejectionReason;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public String getVoterIdNumber() {
        return voterIdNumber;
    }

    public void setVoterIdNumber(String voterIdNumber) {
        this.voterIdNumber = voterIdNumber;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }
}
