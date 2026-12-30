package com.ecopizza.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@DisplayName("Arquitectura Hexagonal Pura y DDD Global (ArchUnit)")
class HexagonalArchitectureTest {

    private static final JavaClasses MAIN_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.ecopizza");

    @Test
    @DisplayName("Dominio global sin frameworks (Spring, JPA, Jackson, Lombok) ni dependencias externas")
    void allDomainPackagesMustBeFrameworkFree() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "jakarta.persistence..",
                        "com.fasterxml.jackson..",
                        "org.springframework..",
                        "lombok..",
                        "..application..",
                        "..infrastructure..",
                        "java.net.http..",
                        "jakarta.mail.."
                );
        rule.check(MAIN_CLASSES);
    }

    @Test
    @DisplayName("Aplicaci\u00f3n global es Java puro: sin Spring, JPA, MapStruct ni infraestructura")
    void allApplicationPackagesMustBePureJavaAndFrameworkFree() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "org.mapstruct..",
                        "..infrastructure..",
                        "jakarta.mail..",
                        "java.net.http..",
                        "javax.imageio..",
                        "java.nio.file.."
                );
        rule.check(MAIN_CLASSES);

        ArchRule adapterClassRule = noClasses()
                .that().resideInAPackage("..application..")
                .should().dependOnClassesThat(
                        resideInAPackage("..infrastructure.out.persistence..")
                                .and(simpleNameEndingWith("Adapter"))
                );
        adapterClassRule.check(MAIN_CLASSES);
    }

    @Test
    @DisplayName("No deben existir servicios heredados en application.service")
    void noLegacyApplicationServicePackageMayRemain() {
        ArchRule rule = noClasses()
                .should().resideInAPackage("..application.service..");
        rule.check(MAIN_CLASSES);
    }

    @Test
    @DisplayName("Controladores web globales solo invocan puertos de entrada (prohibido usecase/port.out/infra.out/JDBC)")
    void allWebControllersMustOnlyUseInputPorts() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..infrastructure.in.web..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..application.usecase..",
                        "..application.service..",
                        "..application.port.out..",
                        "..infrastructure.out..",
                        "org.springframework.jdbc.."
                );
        rule.check(MAIN_CLASSES);
    }

    @Test
    @DisplayName("Entidades JPA globales viven \u00fanicamente en infrastructure.out.persistence")
    void allJpaEntitiesMustResideInPersistence() {
        ArchRule rule = classes()
                .that().areAnnotatedWith(Entity.class)
                .should().resideInAPackage("..infrastructure.out.persistence..");
        rule.check(MAIN_CLASSES);
    }

    @Test
    @DisplayName("Estereotipos y puertos deben ubicarse en sus paquetes hexagonales")
    void stereotypesMustResideInTargetPackages() {
        ArchRule controllersRule = classes()
                .that().areAnnotatedWith(RestController.class)
                .should().resideInAPackage("..infrastructure.in.web..");
        controllersRule.check(MAIN_CLASSES);

        ArchRule reposRule = classes()
                .that().areAssignableTo(JpaRepository.class)
                .should().resideInAPackage("..infrastructure.out.persistence..");
        reposRule.check(MAIN_CLASSES);

        ArchRule appPortsRule = classes()
                .that().resideInAPackage("..application.port..")
                .and().areTopLevelClasses()
                .should().beInterfaces();
        appPortsRule.check(MAIN_CLASSES);

        ArchRule domainPortsRule = classes()
                .that().resideInAPackage("..domain.port..")
                .and().areTopLevelClasses()
                .should().beInterfaces();
        domainPortsRule.check(MAIN_CLASSES);

        ArchRule schedulersRule = methods()
                .that().areAnnotatedWith(Scheduled.class)
                .should().beDeclaredInClassesThat().resideInAPackage("..infrastructure.in.scheduler..");
        schedulersRule.check(MAIN_CLASSES);
    }

    @Test
    @DisplayName("No deben existir clases en los paquetes planos heredados")
    void noClassesMayRemainInLegacyPackages() {
        ArchRule rule = noClasses()
                .should().resideInAnyPackage(
                        "com.ecopizza.controllers..",
                        "com.ecopizza.services..",
                        "com.ecopizza.repositories..",
                        "com.ecopizza.models..",
                        "com.ecopizza.dtos..",
                        "com.ecopizza.mappers..",
                        "com.ecopizza.security..",
                        "com.ecopizza.config..",
                        "com.ecopizza.exceptions..",
                        "com.ecopizza.events..",
                        "com.ecopizza.patterns.."
                );
        rule.check(MAIN_CLASSES);
    }
}
