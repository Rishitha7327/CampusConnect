package com.campusconnect.auth.port.verification;

public interface VerificationEmailPort {

    void sendVerificationEmail(String recipientEmail, String recipientName, String rawToken);
}
