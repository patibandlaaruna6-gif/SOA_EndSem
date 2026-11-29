package com.election.authservice.dto;

import com.election.authservice.entity.Role;
import org.springframework.web.multipart.MultipartFile;

public class RegisterRequest {
    private String username;
    private String email;
    private String password;
    private Role role;
    private String voterIdNumber;
    private MultipartFile voterIdDocument;
    private MultipartFile govtIdDocument;

    public RegisterRequest() {
    }

    public RegisterRequest(String username, String email, String password, Role role) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    public RegisterRequest(String username, String email, String password, Role role, String voterIdNumber, MultipartFile voterIdDocument, MultipartFile govtIdDocument) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.voterIdNumber = voterIdNumber;
        this.voterIdDocument = voterIdDocument;
        this.govtIdDocument = govtIdDocument;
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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getVoterIdNumber() {
        return voterIdNumber;
    }

    public void setVoterIdNumber(String voterIdNumber) {
        this.voterIdNumber = voterIdNumber;
    }

    public MultipartFile getVoterIdDocument() {
        return voterIdDocument;
    }

    public void setVoterIdDocument(MultipartFile voterIdDocument) {
        this.voterIdDocument = voterIdDocument;
    }

    public MultipartFile getGovtIdDocument() {
        return govtIdDocument;
    }

    public void setGovtIdDocument(MultipartFile govtIdDocument) {
        this.govtIdDocument = govtIdDocument;
    }
}
