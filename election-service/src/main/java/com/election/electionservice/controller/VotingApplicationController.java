package com.election.electionservice.controller;

import com.election.electionservice.entity.VotingApplication;
import com.election.electionservice.service.VotingApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
public class VotingApplicationController {

    private final VotingApplicationService votingApplicationService;

    public VotingApplicationController(VotingApplicationService votingApplicationService) {
        this.votingApplicationService = votingApplicationService;
    }

    @PostMapping("/elections/{electionId}/apply")
    public ResponseEntity<?> applyForElection(
            @PathVariable Long electionId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        try {
            VotingApplication application = votingApplicationService.applyForElection(electionId, userId);
            return ResponseEntity.status(HttpStatus.CREATED).body(application);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/admin/elections/{electionId}/applications")
    public ResponseEntity<?> getPendingApplications(
            @PathVariable Long electionId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            List<VotingApplication> applications = votingApplicationService.getPendingApplicationsForElection(electionId, role);
            return ResponseEntity.ok(applications);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/admin/applications/{applicationId}/approve")
    public ResponseEntity<?> approveApplication(
            @PathVariable Long applicationId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            VotingApplication updated = votingApplicationService.approveApplication(applicationId, role);
            return ResponseEntity.ok(updated);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/admin/applications/{applicationId}/reject")
    public ResponseEntity<?> rejectApplication(
            @PathVariable Long applicationId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            VotingApplication updated = votingApplicationService.rejectApplication(applicationId, role);
            return ResponseEntity.ok(updated);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/elections/{electionId}/applications/user/{userId}")
    public ResponseEntity<?> getApplicationStatus(
            @PathVariable Long electionId,
            @PathVariable Long userId) {
        return votingApplicationService.getApplicationForUserAndElection(electionId, userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
