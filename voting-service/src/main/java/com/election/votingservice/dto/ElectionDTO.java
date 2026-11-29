package com.election.votingservice.dto;

import java.time.LocalDateTime;

public class ElectionDTO {

    private Long electionId;
    private String title;
    private LocalDateTime startDate;
    private LocalDateTime endDate;

    private java.util.List<CandidateDTO> candidates = new java.util.ArrayList<>();

    public ElectionDTO() {
    }

    public ElectionDTO(Long electionId, String title, LocalDateTime startDate, LocalDateTime endDate) {
        this.electionId = electionId;
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public ElectionDTO(Long electionId, String title, LocalDateTime startDate, LocalDateTime endDate, java.util.List<CandidateDTO> candidates) {
        this.electionId = electionId;
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
        this.candidates = candidates;
    }

    public boolean isActive(LocalDateTime now) {
        return startDate != null && endDate != null && !now.isBefore(startDate) && !now.isAfter(endDate);
    }

    public boolean hasCandidate(Long candidateId) {
        if (candidates == null || candidates.isEmpty()) {
            return true; // Fallback if candidates not populated in DTO
        }
        return candidates.stream().anyMatch(c -> c.getCandidateId() != null && c.getCandidateId().equals(candidateId));
    }

    public Long getElectionId() {
        return electionId;
    }

    public void setElectionId(Long electionId) {
        this.electionId = electionId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }
}
