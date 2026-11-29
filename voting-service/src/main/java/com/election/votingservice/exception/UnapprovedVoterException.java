package com.election.votingservice.exception;

public class UnapprovedVoterException extends RuntimeException {
    public UnapprovedVoterException(String message) {
        super(message);
    }
}
