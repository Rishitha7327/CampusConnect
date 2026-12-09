package com.campusconnect.auth.entity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;

import com.campusconnect.reference.converter.ReferenceIdConverters;
import com.campusconnect.reference.enums.TokenType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(
        name = "user_tokens",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_user_tokens_hash",
                columnNames = "token_hash"),
        indexes = {
            @Index(name = "ix_user_tokens_user_type", columnList = "user_id, token_type_id, used_at"),
            @Index(name = "ix_user_tokens_expires", columnList = "expires_at")
        })
public class UserToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "token_id", nullable = false, updatable = false)
    private Long tokenId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Convert(converter = ReferenceIdConverters.TokenTypeConverter.class)
    @Column(name = "token_type_id", nullable = false, updatable = false)
    private TokenType tokenType;

    @Column(name = "token_hash", nullable = false, length = 64, columnDefinition = "char(64)")
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @Column(name = "requested_ip", length = 45)
    private String requestedIp;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected UserToken() {
    }

    public UserToken(User user, TokenType tokenType, String tokenHash, LocalDateTime expiresAt) {
        this.user = Objects.requireNonNull(user, "user must not be null");
        this.tokenType = Objects.requireNonNull(tokenType, "tokenType must not be null");
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash must not be null");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
    }

    public Long getTokenId() { return tokenId; }
    public User getUser() { return user; }
    public TokenType getTokenType() { return tokenType; }
    public String getTokenHash() { return tokenHash; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public LocalDateTime getUsedAt() { return usedAt; }
    public String getRequestedIp() { return requestedIp; }
    public Instant getCreatedAt() { return createdAt; }

    public void markUsed(LocalDateTime usedAt) {
        this.usedAt = Objects.requireNonNull(usedAt, "usedAt must not be null");
    }
}
