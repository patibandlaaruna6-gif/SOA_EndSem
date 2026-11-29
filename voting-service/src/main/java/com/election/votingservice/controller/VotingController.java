package com.election.votingservice.controller;

import com.election.votingservice.dto.VoteRequest;
import com.election.votingservice.exception.DuplicateVoteException;
import com.election.votingservice.exception.ElectionInactiveException;
import com.election.votingservice.service.VotingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/votes")
public class VotingController {

    private static final Logger log = LoggerFactory.getLogger(VotingController.class);

    private final VotingService votingService;

    @Value("${server.port:8083}")
    private String serverPort;

    public VotingController(VotingService votingService) {
        this.votingService = votingService;
    }

    @PostMapping("/cast")
    public ResponseEntity<?> castVote(
            @RequestBody VoteRequest voteRequest,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        log.info("Processing /votes/cast request on voting-service instance port: {}", serverPort);
        try {
            if (userIdHeader == null || userIdHeader.isBlank()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing authenticated user identity");
            }
            Long authenticatedUserId = Long.parseLong(userIdHeader);
            votingService.castVote(authenticatedUserId, voteRequest);
            return ResponseEntity.ok("Vote cast successfully (Served by instance port: " + serverPort + ")");
        } catch (NumberFormatException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid authenticated user identity format");
        } catch (com.election.votingservice.exception.UnapprovedVoterException | SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (DuplicateVoteException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (ElectionInactiveException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

}
