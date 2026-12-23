package ru.uniproject.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackages;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArchitectureTest {

    private static final String ROOT = "ru.uniproject";
    private static final List<String> MODULES = List.of("user", "topic", "project", "stage", "result");

    private static final JavaClasses APPLICATION = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages(ROOT);

    @Test
    void modulesHaveNoCycles() {
        slices().matching(ROOT + ".(*)..")
                .should().beFreeOfCycles()
                .check(APPLICATION);
    }

    @Test
    void modulesFollowDependencyDirections() {
        checkDependencies("user");
        checkDependencies("topic", "user");
        checkDependencies("project", "user", "topic");
        checkDependencies("stage", "project");
        checkDependencies("result", "user", "project");
    }

    private void checkDependencies(String module, String... dependencies) {
        List<String> allowed = new ArrayList<>();
        allowed.add(ROOT + "." + module + "..");
        allowed.add(ROOT + ".common..");

        // Модули используют сервисы и связанные JPA-сущности разрешённых модулей.
        for (String dependency : dependencies) {
            allowed.add(ROOT + "." + dependency + ".service..");
            allowed.add(ROOT + "." + dependency + ".entity..");
        }

        noClasses().that().resideInAPackage(ROOT + "." + module + "..")
                .should().dependOnClassesThat(resideInAPackage(ROOT + "..")
                        .and(resideOutsideOfPackages(allowed.toArray(String[]::new))))
                .check(APPLICATION);
    }

    @Test
    void repositoriesStayInsideTheirModule() {
        for (String module : MODULES) {
            String base = ROOT + "." + module;
            classes().that().resideInAPackage(base + ".repository..")
                    .should().onlyHaveDependentClassesThat()
                    .resideInAnyPackage(base + ".service..", base + ".repository..")
                    .check(APPLICATION);
        }
    }

    @Test
    void webLayerDoesNotAccessRepositories() {
        noClasses().that().resideInAnyPackage(ROOT + ".*.controller..", ROOT + ".common.web..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".*.repository..")
                .check(APPLICATION);
    }

    @Test
    void servicesDoNotDependOnControllers() {
        noClasses().that().resideInAPackage(ROOT + ".*.service..")
                .should().dependOnClassesThat().resideInAnyPackage(ROOT + ".*.controller..", ROOT + ".common.web..")
                .check(APPLICATION);
    }

    @Test
    void entitiesDoNotDependOnApplicationLayers() {
        noClasses().that().resideInAPackage(ROOT + ".*.entity..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + ".*.controller..", ROOT + ".*.service..", ROOT + ".*.repository..")
                .check(APPLICATION);
    }

    @Test
    void repositoriesDoNotDependOnServicesOrControllers() {
        noClasses().that().resideInAPackage(ROOT + ".*.repository..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + ".*.controller..", ROOT + ".*.service..")
                .check(APPLICATION);
    }
}
