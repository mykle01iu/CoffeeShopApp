package com.coffeeshop.backend.service;

import com.coffeeshop.backend.repository.OtpCodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtpAttemptService {
    private final OtpCodeRepository otpCodes;

    public OtpAttemptService(OtpCodeRepository otpCodes) {
        this.otpCodes = otpCodes;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void incrementFailedAttempt(Long otpCodeId) {
        otpCodes.incrementAttemptCount(otpCodeId);
    }
}
