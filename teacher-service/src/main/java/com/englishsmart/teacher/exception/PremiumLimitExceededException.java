package com.englishsmart.teacher.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
public class PremiumLimitExceededException extends RuntimeException {
    public PremiumLimitExceededException(String message) {
        super(message);
    }
}
