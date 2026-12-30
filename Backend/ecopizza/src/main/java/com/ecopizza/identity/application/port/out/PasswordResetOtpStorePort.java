package com.ecopizza.identity.application.port.out;

import java.time.LocalDateTime;
import java.util.function.BiPredicate;

public interface PasswordResetOtpStorePort {

    void storeOtp(Long userId, String email, String codeHash, LocalDateTime expiresAt);

    void validateOtp(String email, String rawCode, boolean consume, BiPredicate<String, String> hashMatcher);
}
