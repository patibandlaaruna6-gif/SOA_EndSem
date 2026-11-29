package com.election.votingservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class ElectionInactiveException extends RuntimeException {
    public ElectionInactiveException(String message) {
        super(message);
    }
}
