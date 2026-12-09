package com.campusconnect.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;

import com.campusconnect.academic.entity.FacultyProfile;
import com.campusconnect.academic.entity.FacultyProfilePicture;
import com.campusconnect.academic.repository.FacultyProfilePictureRepository;
import com.campusconnect.academic.repository.FacultyProfileRepository;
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
class FacultyProfilePersistenceIT {

    private static final MysqlIntegrationTestDatabase MYSQL =
            MysqlIntegrationTestDatabase.create("faculty_profile");

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FacultyProfileRepository facultyProfileRepository;

    @Autowired
    private FacultyProfilePictureRepository pictureRepository;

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
    void persistsProfessionalExperiencePictureAndActivationWithTheV5Schema() {
        jdbcTemplate.execute("""
                CREATE TABLE faculty_profiles (
                  user_id BIGINT UNSIGNED NOT NULL,
                  faculty_number VARCHAR(30) NOT NULL,
                  department_id INT UNSIGNED NOT NULL,
                  cabin_id INT UNSIGNED NULL,
                  designation VARCHAR(100) NOT NULL,
                  qualification VARCHAR(255) NULL,
                  research_interests VARCHAR(500) NULL,
                  bio TEXT NULL,
                  joined_on DATE NULL,
                  is_listed_in_directory TINYINT(1) NOT NULL DEFAULT 1,
                  PRIMARY KEY (user_id),
                  UNIQUE KEY uq_faculty_profiles_number (faculty_number)
                ) ENGINE=InnoDB
                """);
        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema",
                        "V4__faculty_directory_profile_management.sql").toFile()))
                .execute(dataSource);
        new ResourceDatabasePopulator(new FileSystemResource(
                Path.of("..", "database", "schema",
                        "V5__faculty_profile_activation.sql").toFile()))
                .execute(dataSource);

        FacultyProfile profile = new FacultyProfile(
                42L,
                "F-2042",
                7,
                "Professor",
                "Ph.D.",
                "Distributed systems",
                "Faculty biography",
                "Teaching and industry experience",
                LocalDate.of(2018, 8, 1),
                true);
        facultyProfileRepository.saveAndFlush(profile);
        pictureRepository.saveAndFlush(
                new FacultyProfilePicture(42L, "image/png", new byte[] {1, 2, 3}));
        entityManager.clear();

        FacultyProfile reloadedProfile = facultyProfileRepository.findById(42L).orElseThrow();
        FacultyProfilePicture reloadedPicture = pictureRepository.findById(42L).orElseThrow();
        assertThat(reloadedProfile.getProfessionalExperience())
                .isEqualTo("Teaching and industry experience");
        assertThat(reloadedProfile.getFacultyNumber()).isEqualTo("F-2042");
        assertThat(reloadedProfile.isActive()).isTrue();
        assertThat(reloadedPicture.getMediaType()).isEqualTo("image/png");
        assertThat(reloadedPicture.getImageData()).containsExactly(1, 2, 3);
    }
}
