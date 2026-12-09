package com.campusconnect.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.profile.entity.StudentProfilePicture;
import com.campusconnect.profile.repository.StudentProfilePictureRepository;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import com.campusconnect.testutil.MysqlIntegrationTestDatabase;
import jakarta.persistence.EntityManager;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("integration")
class StudentProfilePersistenceIT {

    private static final MysqlIntegrationTestDatabase MYSQL =
            MysqlIntegrationTestDatabase.create("student_profile");

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentProfilePictureRepository studentProfilePictureRepository;

    @Autowired
    private EntityManager entityManager;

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

    @Test
    void persistsStudentPersonalFieldsAndProfilePictureUsingTheV3Schema() {
        jdbcTemplate.execute("""
                CREATE TABLE users (
                  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                  name VARCHAR(150) NOT NULL,
                  email VARCHAR(255) NOT NULL,
                  password_hash VARCHAR(255) NOT NULL,
                  phone VARCHAR(20) NULL,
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
                  PRIMARY KEY (user_id)
                ) ENGINE=InnoDB
                """);
        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema",
                        "V3__student_profile_personal_information.sql").toFile()))
                .execute(dataSource);

        jdbcTemplate.update("""
                INSERT INTO users (user_id, name, email, password_hash, role_id, account_status_id)
                VALUES (42, 'Alex Student', 'alex@example.test', '$2a$12$test-hash', 3, 2)
                """);

        User user = userRepository.findById(42L).orElseThrow();
        user.setDateOfBirth(LocalDate.of(2004, 5, 6));
        user.setAddress("12 Campus Road");
        userRepository.saveAndFlush(user);

        byte[] image = new byte[] {1, 2, 3, 4};
        studentProfilePictureRepository.saveAndFlush(
                new StudentProfilePicture(42L, "image/png", image));
        entityManager.clear();

        User reloadedUser = userRepository.findById(42L).orElseThrow();
        StudentProfilePicture reloadedPicture =
                studentProfilePictureRepository.findById(42L).orElseThrow();
        assertThat(reloadedUser.getDateOfBirth()).isEqualTo(LocalDate.of(2004, 5, 6));
        assertThat(reloadedUser.getAddress()).isEqualTo("12 Campus Road");
        assertThat(reloadedUser.getRole()).isEqualTo(Role.STUDENT);
        assertThat(reloadedUser.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(reloadedPicture.getMediaType()).isEqualTo("image/png");
        assertThat(reloadedPicture.getImageData()).containsExactly(image);
    }
}
