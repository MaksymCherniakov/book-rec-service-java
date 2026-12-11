package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.ParameterError;

import java.util.List;

public class InvalidRequestException extends RuntimeException {

    // transient: an exception is Serializable, but this one is never serialized
    private final transient List<ParameterError> errors;

    public InvalidRequestException(List<ParameterError> errors) {
        super("Request is invalid");
        this.errors = List.copyOf(errors);
    }

    public List<ParameterError> getErrors() {
        return errors;
    }

}
