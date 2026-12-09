package com.campusconnect.notification.email;

record EncryptedEmailPayload(byte[] nonce, byte[] ciphertext) {

    EncryptedEmailPayload {
        nonce = nonce.clone();
        ciphertext = ciphertext.clone();
    }

    @Override
    public byte[] nonce() {
        return nonce.clone();
    }

    @Override
    public byte[] ciphertext() {
        return ciphertext.clone();
    }
}
