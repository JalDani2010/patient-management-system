package com.pm.patient_service.exception;

public class PatientNotFindException extends RuntimeException {
    public PatientNotFindException(String message) {
        super(message);
    }
}
