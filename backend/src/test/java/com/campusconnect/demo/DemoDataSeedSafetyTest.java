package com.campusconnect.demo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DemoDataSeedSafetyTest {

    @Test
    void allowsOnlyConfirmedLoopbackDevelopmentDatabase() {
        assertDoesNotThrow(() -> DemoDataSeedRunner.DemoSeedSafety.requireSafeTarget(
                "jdbc:mysql://127.0.0.1:3306/campusconnect_v2_dev?useSSL=false",
                "campusconnect_v2_dev",
                true,
                true));
    }

    @Test
    void rejectsWrongDatabaseEvenWhenTheUrlIsLocal() {
        assertThrows(IllegalStateException.class, () ->
                DemoDataSeedRunner.DemoSeedSafety.requireSafeTarget(
                        "jdbc:mysql://localhost:3306/campusconnect_prod",
                        "campusconnect_prod",
                        true,
                        true));
    }

    @Test
    void rejectsRemoteDatabaseEvenWhenItsNameMatches() {
        assertThrows(IllegalStateException.class, () ->
                DemoDataSeedRunner.DemoSeedSafety.requireSafeTarget(
                        "jdbc:mysql://db.example.test:3306/campusconnect_v2_dev",
                        "campusconnect_v2_dev",
                        true,
                        true));
    }

    @Test
    void requiresExplicitProfileAndConfirmation() {
        assertThrows(IllegalStateException.class, () ->
                DemoDataSeedRunner.DemoSeedSafety.requireSafeTarget(
                        "jdbc:mysql://localhost/campusconnect_v2_dev",
                        "campusconnect_v2_dev",
                        false,
                        true));
        assertThrows(IllegalStateException.class, () ->
                DemoDataSeedRunner.DemoSeedSafety.requireSafeTarget(
                        "jdbc:mysql://localhost/campusconnect_v2_dev",
                        "campusconnect_v2_dev",
                        true,
                        false));
    }
}
