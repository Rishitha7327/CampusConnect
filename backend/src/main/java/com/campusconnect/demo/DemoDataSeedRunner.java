package com.campusconnect.demo;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("demo-seed")
public class DemoDataSeedRunner implements ApplicationRunner, EnvironmentAware {

    private final DemoDataSeeder seeder;
    private final JdbcTemplate jdbc;
    private final String jdbcUrl;
    private final String password;
    private final boolean confirmed;
    private Environment environment;

    public DemoDataSeedRunner(
            DemoDataSeeder seeder,
            JdbcTemplate jdbc,
            @Value("${spring.datasource.url:}") String jdbcUrl,
            @Value("${CAMPUSCONNECT_DEMO_SEED_PASSWORD:}") String password,
            @Value("${campusconnect.demo-seed.confirm:false}") boolean confirmed) {
        this.seeder = Objects.requireNonNull(seeder);
        this.jdbc = Objects.requireNonNull(jdbc);
        this.jdbcUrl = jdbcUrl;
        this.password = password;
        this.confirmed = confirmed;
    }

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = Objects.requireNonNull(environment);
    }

    @Override
    public void run(ApplicationArguments args) {
        DemoSeedSafety.requireSafeTarget(
                jdbcUrl,
                jdbc.queryForObject("select database()", String.class),
                confirmed,
                Arrays.asList(environment.getActiveProfiles()).contains("demo-seed"));
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "CAMPUSCONNECT_DEMO_SEED_PASSWORD must be supplied by the local seed script.");
        }

        DemoDataSeeder.SeedSummary summary = seeder.seed(password);
        System.out.printf(
                Locale.ROOT,
                "Demo seed complete: %d accounts; %d published opportunities; "
                        + "%d pending meeting requests. All account logins passed.%n",
                summary.accounts(),
                summary.opportunities(),
                summary.meetingRequests());
    }

    static final class DemoSeedSafety {

        private static final String DATABASE_NAME = "campusconnect_v2_dev";
        private static final Pattern MYSQL_URL = Pattern.compile(
                "^jdbc:mysql://(?:\\[([^]]+)\\]|([^:/?]+))(?::\\d+)?/([^?;]+)(?:[?;].*)?$",
                Pattern.CASE_INSENSITIVE);

        private DemoSeedSafety() {
        }

        static void requireSafeTarget(
                String jdbcUrl,
                String actualDatabase,
                boolean confirmed,
                boolean demoSeedProfileActive) {
            if (!confirmed || !demoSeedProfileActive) {
                throw new IllegalStateException(
                        "Demo seeding requires the explicit demo-seed profile and confirmation.");
            }
            if (jdbcUrl == null) {
                throw new IllegalStateException("The configured database is not a local MySQL target.");
            }
            Matcher matcher = MYSQL_URL.matcher(jdbcUrl);
            if (!matcher.matches()) {
                throw new IllegalStateException("The configured database is not a local MySQL target.");
            }

            String host = matcher.group(1) == null ? matcher.group(2) : matcher.group(1);
            String urlDatabase = matcher.group(3);
            String normalizedHost = host.toLowerCase(Locale.ROOT);
            if (!(normalizedHost.equals("localhost")
                    || normalizedHost.equals("127.0.0.1")
                    || normalizedHost.equals("::1"))
                    || !DATABASE_NAME.equals(urlDatabase)
                    || !DATABASE_NAME.equals(actualDatabase)) {
                throw new IllegalStateException(
                        "Demo seeding is restricted to the local campusconnect_v2_dev database.");
            }
        }
    }
}
