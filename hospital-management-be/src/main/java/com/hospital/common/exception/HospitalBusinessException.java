package com.hospital.common.exception;

import org.springframework.http.HttpStatus;
import com.hospital.user.entity.Status;

public class HospitalBusinessException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    public HospitalBusinessException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}

