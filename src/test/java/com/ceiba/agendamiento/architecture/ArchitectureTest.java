package com.ceiba.agendamiento.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.ceiba.agendamiento");

    @Test
    void domainMustNotDependOnFrameworksApiApplicationOrInfrastructure() {
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework..",
                        "jakarta..",
                        "software.amazon.awssdk..",
                        "com.amazonaws..",
                        "com.ceiba.agendamiento.api..",
                        "com.ceiba.agendamiento.application..",
                        "com.ceiba.agendamiento.infrastructure.."
                )
                .check(CLASSES);
    }

    @Test
    void applicationMustNotDependOnApiOrInfrastructure() {
        noClasses()
                .that()
                .resideInAPackage("..application..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "com.ceiba.agendamiento.api..",
                        "com.ceiba.agendamiento.infrastructure.."
                )
                .check(CLASSES);
    }

    @Test
    void controllersMustNotDependOnInfrastructureAdapters() {
        noClasses()
                .that()
                .resideInAPackage("..api.controller..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..infrastructure..")
                .check(CLASSES);
    }

    @Test
    void controllersMustBeAnnotatedAsRestControllers() {
        classes()
                .that()
                .resideInAPackage("..api.controller..")
                .should()
                .beAnnotatedWith(RestController.class)
                .check(CLASSES);
    }

    @Test
    void repositoriesMustImplementPortsFromDomain() {
        classes()
                .that()
                .resideInAPackage("..infrastructure.persistence..")
                .and()
                .haveSimpleNameEndingWith("RepositoryAdapter")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..domain.port..")
                .check(CLASSES);
    }
}