package com.election.votingservice.dto;

public class CandidateDTO {
    private Long candidateId;
    private String name;

    public CandidateDTO() {
    }

    public CandidateDTO(Long candidateId, String name) {
        this.candidateId = candidateId;
        this.name = name;
    }

    public Long getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(Long candidateId) {
        this.candidateId = candidateId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
