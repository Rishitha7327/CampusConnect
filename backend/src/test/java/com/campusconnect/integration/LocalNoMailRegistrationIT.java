package com.campusconnect.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import com.campusconnect.auth.dto.RegistrationRequest;
import com.campusconnect.auth.port.notification.AccountNotificationPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.auth.service.RegistrationService;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.config.PasswordEncodingConfig;
import com.campusconnect.notification.service.UnavailableVerificationEmailPort;
import com.campusconnect.reference.enums.Role;
import com.campusconnect.testutil.MysqlIntegrationTestDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.Mockito.mock;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("local-no-mail")
@Import({
    RegistrationService.class,
    com.campusconnect.auth.service.EmailVerificationService.class,
    PasswordEncodingConfig.class,
    UnavailableVerificationEmailPort.class,
    LocalNoMailRegistrationIT.NotificationTestConfiguration.class
})
class LocalNoMailRegistrationIT {

    private static final String DATABASE_SUFFIX =
            UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    private static final MysqlIntegrationTestDatabase MYSQL =
            MysqlIntegrationTestDatabase.create("no_mail_" + DATABASE_SUFFIX);
    private static final String EMAIL = "no-mail-" + DATABASE_SUFFIX + "@example.test";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RegistrationService registrationService;

    @TestConfiguration(proxyBeanMethods = false)
    static class NotificationTestConfiguration {

        @Bean
        AccountNotificationPort accountNotificationPort() {
            return mock(AccountNotificationPort.class);
        }
    }

    @AfterAll
    static void closeDatabase() {
        MYSQL.close();
    }

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @BeforeEach
    void createMinimalSchema() {
        jdbcTemplate.execute("""
                CREATE TABLE users (
                  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                  name VARCHAR(150) NOT NULL,
                  email VARCHAR(255) NOT NULL,
                  password_hash VARCHAR(255) NOT NULL,
                  phone VARCHAR(20) NULL,
                  date_of_birth DATE NULL,
                  address VARCHAR(500) NULL,
                  role_id TINYINT UNSIGNED NOT NULL,
                  account_status_id TINYINT UNSIGNED NOT NULL,
                  profile_picture VARCHAR(512) NULL,
                  email_verified_at DATETIME NULL,
                  last_login_at DATETIME NULL,
                  status_reason VARCHAR(500) NULL,
                  status_changed_at DATETIME NULL,
                  status_changed_by BIGINT UNSIGNED NULL,
                  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                  PRIMARY KEY (user_id),
                  UNIQUE KEY uq_users_email (email),
                  UNIQUE KEY uq_users_user_role (user_id, role_id)
                ) ENGINE=InnoDB
                """);
        jdbcTemplate.execute("""
                CREATE TABLE user_tokens (
                  token_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                  user_id BIGINT UNSIGNED NOT NULL,
                  token_type_id TINYINT UNSIGNED NOT NULL,
                  token_hash CHAR(64) NOT NULL,
                  expires_at DATETIME NOT NULL,
                  used_at DATETIME NULL,
                  requested_ip VARCHAR(45) NULL,
                  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                  PRIMARY KEY (token_id),
                  UNIQUE KEY uq_user_tokens_hash (token_hash),
                  CONSTRAINT fk_user_tokens_user
                    FOREIGN KEY (user_id) REFERENCES users (user_id)
                ) ENGINE=InnoDB
                """);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void registrationReturns503AndRollsBackUserAndVerificationToken() {
        RegistrationRequest request = new RegistrationRequest(
                "Local Test Student",
                EMAIL,
                "test-only-password",
                "555-0101",
                Role.STUDENT);

        assertThatThrownBy(() -> registrationService.register(request))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus().value()).isEqualTo(503);
                    assertThat(apiException.getCode()).isEqualTo("VERIFICATION_EMAIL_FAILED");
                });

        assertThat(userRepository.existsByEmail(EMAIL)).isFalse();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_tokens", Long.class)).isZero();
    }
}
