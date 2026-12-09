package com.campusconnect.reference.exception;

public class UnknownLookupIdException extends IllegalArgumentException {

    public UnknownLookupIdException(Class<?> lookupType, Integer id) {
        super("Unknown database lookup ID " + id + " for " + lookupType.getSimpleName());
    }
}
