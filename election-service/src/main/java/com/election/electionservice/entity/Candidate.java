package com.election.electionservice.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public class Candidate {

    private Long candidateId;
    private String name;

    public Candidate() {
    }

    public Candidate(Long candidateId, String name) {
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
