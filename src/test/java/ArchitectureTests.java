import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = {"domain", "engine", "exception", "app"}, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTests {

    @ArchTest
    static final ArchRule domainShouldOnlyDependOnDomainAndJava =
            classes().that().resideInAPackage("domain..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage("domain..", "java..");

    @ArchTest
    static final ArchRule exceptionShouldOnlyDependOnExceptionAndJava =
            classes().that().resideInAPackage("exception..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage("exception..", "java..");

    @ArchTest
    static final ArchRule engineShouldOnlyDependOnEngineDomainAndJava =
            classes().that().resideInAPackage("engine..")
                    .should().onlyDependOnClassesThat()
                    .resideInAnyPackage("engine..", "domain..", "exception..", "com.fasterxml.jackson.annotation..", "java..");

    @ArchTest
    static final ArchRule domainShouldNotDependOnEngine =
            noClasses().that().resideInAPackage("domain..")
                    .should().dependOnClassesThat().resideInAPackage("engine..");

    @ArchTest
    static final ArchRule packagesShouldBeFreeOfCycles =
            slices().matching("(**)").should().beFreeOfCycles();
}
