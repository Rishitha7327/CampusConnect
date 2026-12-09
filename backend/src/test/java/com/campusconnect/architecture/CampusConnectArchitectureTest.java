package com.campusconnect.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.util.List;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

@AnalyzeClasses(
        packages = "com.campusconnect",
        importOptions = ImportOption.DoNotIncludeTests.class)
class CampusConnectArchitectureTest {

    private static final List<String> FEATURES = List.of(
            "auth", "academic", "profile", "messaging", "notification", "curriculum",
            "meeting", "announcement", "club", "internship", "timetable", "assignment",
            "exam", "material", "attendance", "audit", "reference", "workspace");

    private static final String[] FEATURE_PACKAGES = FEATURES.stream()
            .map(feature -> "com.campusconnect." + feature + "..")
            .toArray(String[]::new);

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule controllers_do_not_depend_on_repositories =
            noClasses().that().resideInAPackage("..controller..")
                    .should().dependOnClassesThat().resideInAPackage("..repository..");

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule repositories_do_not_depend_on_services =
            noClasses().that().resideInAPackage("..repository..")
                    .should().dependOnClassesThat().resideInAPackage("..service..");

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule controllers_do_not_depend_on_entities =
            noClasses().that().areAnnotatedWith(RestController.class)
                    .should().dependOnClassesThat().resideInAPackage("..entity..");

    @ArchTest
    static final ArchRule rest_controllers_use_api_dtos =
            classes().that().areAnnotatedWith(RestController.class)
                    .should(new ArchCondition<>("use API DTOs") {
                        @Override
                        public void check(JavaClass controller, ConditionEvents events) {
                            boolean usesDto = controller.getDirectDependenciesFromSelf().stream()
                                    .map(Dependency::getTargetClass)
                                    .map(JavaClass::getPackageName)
                                    .anyMatch(packageName -> packageName.endsWith(".dto")
                                            || packageName.contains(".dto.")
                                            || packageName.equals("com.campusconnect.common.dto")
                                            || packageName.equals("com.campusconnect.common.response"));
                            if (!usesDto) {
                                events.add(SimpleConditionEvent.violated(controller,
                                        controller.getName() + " does not depend on an API DTO"));
                            }
                        }
                    });

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule features_do_not_depend_on_controllers =
            noClasses().that().resideInAnyPackage(FEATURE_PACKAGES)
                    .should().dependOnClassesThat().resideInAPackage("..controller..");

    @ArchTest
    static final com.tngtech.archunit.lang.ArchRule packages_have_no_cycles =
            slices().matching("com.campusconnect.(*)..").should().beFreeOfCycles();

    @Test
    void crossFeatureReferencesTargetPortsAndNotificationOnlyTargetsAuth() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages("com.campusconnect");
        classes().that().resideInAnyPackage(FEATURE_PACKAGES)
                .should(new ArchCondition<>("use only approved cross-feature ports") {
                    @Override
                    public void check(JavaClass source, ConditionEvents events) {
                        String sourceFeature = featureOf(source.getPackageName());
                        for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
                            JavaClass target = dependency.getTargetClass();
                            String targetFeature = featureOf(target.getPackageName());
                            if (targetFeature == null || sourceFeature.equals(targetFeature)) {
                                continue;
                            }
                            boolean notificationViolation = sourceFeature.equals("notification")
                                    && !targetFeature.equals("auth");
                            String targetPackage = target.getPackageName();
                            boolean sharedReferenceType = targetFeature.equals("reference")
                                    && (targetPackage.equals("com.campusconnect.reference.enums")
                                            || targetPackage.startsWith("com.campusconnect.reference.enums.")
                                            || targetPackage.equals("com.campusconnect.reference.converter")
                                            || targetPackage.startsWith(
                                                    "com.campusconnect.reference.converter."));
                            boolean nonPortDependency = !sharedReferenceType
                                    && !targetPackage.startsWith(
                                            "com.campusconnect." + targetFeature + ".port.");
                            if (notificationViolation || nonPortDependency) {
                                events.add(SimpleConditionEvent.violated(source,
                                        source.getName() + " depends on " + target.getName()
                                                + " outside the approved feature port boundary"));
                            }
                        }
                    }
                }).check(classes);
    }

    private static String featureOf(String packageName) {
        for (String feature : FEATURES) {
            if (packageName.equals("com.campusconnect." + feature)
                    || packageName.startsWith("com.campusconnect." + feature + ".")) {
                return feature;
            }
        }
        return null;
    }
}
