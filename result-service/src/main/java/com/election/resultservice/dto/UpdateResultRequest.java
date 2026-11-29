package com.election.resultservice.dto;

public class UpdateResultRequest {

    private Long electionId;
    private Long candidateId;

    public UpdateResultRequest() {
    }

    public UpdateResultRequest(Long electionId, Long candidateId) {
        this.electionId = electionId;
        this.candidateId = candidateId;
    }

    public Long getElectionId() {
        return electionId;
    }

    public void setElectionId(Long electionId) {
        this.electionId = electionId;
    }

    public Long getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(Long candidateId) {
        this.candidateId = candidateId;
    }
}
