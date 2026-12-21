package com.insurance.application.exception;

/** Thrown when a request is well formed but breaks a business rule (invalid status change, duplicate user ...). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
