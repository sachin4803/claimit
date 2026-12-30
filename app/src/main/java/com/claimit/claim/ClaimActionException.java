package com.claimit.claim;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The step is not possible now, for example because the other person has already acted. */
@ResponseStatus(HttpStatus.CONFLICT)
public class ClaimActionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ClaimActionException(String message) {
        super(message);
    }
}
