package com.campusconnect.auth.port.verification;

public interface PasswordResetEmailPort {

    void sendPasswordResetEmail(String recipientEmail, String recipientName, String rawToken);
}
