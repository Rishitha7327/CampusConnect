package com.campusconnect.bootstrap;

import java.io.Console;
import java.util.Arrays;

import com.campusconnect.auth.entity.AdminProfile;
import com.campusconnect.auth.service.InitialAdminBootstrapService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

public class InitialAdminBootstrapRunner implements ApplicationRunner {

    private final InitialAdminBootstrapService bootstrapService;

    public InitialAdminBootstrapRunner(InitialAdminBootstrapService bootstrapService) {
        this.bootstrapService = bootstrapService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!args.containsOption("confirm-initial-admin-bootstrap")) {
            throw new IllegalArgumentException(
                    "Add --confirm-initial-admin-bootstrap to explicitly create the first Admin.");
        }

        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException(
                    "An interactive terminal is required so the password can be entered without echo.");
        }

        String name = requiredInput(console, "Administrator name: ");
        String email = requiredInput(console, "Email address: ");
        String administratorNumber = requiredInput(console, "Administrator number: ");
        String designation = requiredInput(console, "Designation: ");
        char[] password = null;
        char[] confirmation = null;
        try {
            password = console.readPassword("Password (minimum 12 characters): ");
            confirmation = console.readPassword("Confirm password: ");
            if (password == null || confirmation == null || !Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("The passwords did not match.");
            }

            AdminProfile profile = bootstrapService.createInitialAdmin(
                    name, email, administratorNumber, designation, password);
            console.printf("Initial Admin account created (user ID %d).%n", profile.getUserId());
        } finally {
            clear(password);
            clear(confirmation);
        }
    }

    private String requiredInput(Console console, String prompt) {
        String value = console.readLine(prompt);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("All administrator details are required.");
        }
        return value;
    }

    private void clear(char[] value) {
        if (value != null) {
            Arrays.fill(value, '\0');
        }
    }
}
