package com.campusconnectbootstrap;

import java.util.Arrays;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.auth.service.InitialAdminBootstrapService;
import com.campusconnect.bootstrap.InitialAdminBootstrapRunner;
import com.campusconnect.config.PasswordEncodingConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration(excludeName = {
    "org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration",
    "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration",
    "org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration"
})
@EntityScan(basePackageClasses = User.class)
@EnableJpaRepositories(basePackageClasses = UserRepository.class)
@Import({
    InitialAdminBootstrapRunner.class,
    InitialAdminBootstrapService.class,
    PasswordEncodingConfig.class
})
public class InitialAdminBootstrapApplication {

    private static final String CONFIRMATION_ARGUMENT = "--confirm-initial-admin-bootstrap";

    private InitialAdminBootstrapApplication() {
    }

    public static void main(String[] args) {
        if (!Arrays.asList(args).contains(CONFIRMATION_ARGUMENT)) {
            throw new IllegalArgumentException(
                    "Refusing to start without " + CONFIRMATION_ARGUMENT + ".");
        }
        if (System.console() == null) {
            throw new IllegalStateException(
                    "Run this command from an interactive terminal; password input must not be echoed.");
        }

        SpringApplication bootstrap = new SpringApplicationBuilder(InitialAdminBootstrapApplication.class)
                .web(WebApplicationType.NONE)
                .build();
        try (var context = bootstrap.run(args)) {
            SpringApplication.exit(context);
        }
    }
}
