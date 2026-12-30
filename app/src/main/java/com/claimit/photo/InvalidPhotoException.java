package com.claimit.photo;

/** The uploaded file is not a photo we can use. The message is safe to show to the user. */
public class InvalidPhotoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidPhotoException(String message) {
        super(message);
    }
}
