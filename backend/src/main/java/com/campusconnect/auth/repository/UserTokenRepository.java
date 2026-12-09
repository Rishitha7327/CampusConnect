package com.campusconnect.auth.repository;

import java.time.LocalDateTime;
import java.time.Instant;
import java.util.Optional;

import com.campusconnect.auth.entity.UserToken;
import com.campusconnect.reference.enums.TokenType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserTokenRepository extends JpaRepository<UserToken, Long> {

    @Query("""
            select count(token) from UserToken token
            where token.user.userId = :userId
              and token.tokenType = :tokenType
              and token.createdAt >= :createdAfter
            """)
    long countTokensCreatedSince(
            @Param("userId") Long userId,
            @Param("tokenType") TokenType tokenType,
            @Param("createdAfter") Instant createdAfter);

    @Modifying
    @Query("""
            update UserToken token
            set token.usedAt = :usedAt
            where token.user.userId = :userId
              and token.tokenType = :tokenType
              and token.usedAt is null
            """)
    int invalidateUnusedTokens(
            @Param("userId") Long userId,
            @Param("tokenType") TokenType tokenType,
            @Param("usedAt") LocalDateTime usedAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from UserToken token where token.tokenHash = :tokenHash")
    Optional<UserToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}
