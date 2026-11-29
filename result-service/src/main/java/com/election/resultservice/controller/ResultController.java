package com.election.resultservice.controller;

import com.election.resultservice.dto.UpdateResultRequest;
import com.election.resultservice.entity.Result;
import com.election.resultservice.service.ResultService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/results")
public class ResultController {

    private final ResultService resultService;

    public ResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    @PostMapping("/update")
    public ResponseEntity<?> updateResult(@RequestBody UpdateResultRequest request) {
        try {
            Result updated = resultService.updateResult(request.getElectionId(), request.getCandidateId());
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    @GetMapping("/{electionId}")
    public ResponseEntity<?> getResultsByElectionId(
            @PathVariable Long electionId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        try {
            List<Result> results = resultService.getResultsByElectionId(electionId, role);
            return ResponseEntity.ok(results);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }
}
