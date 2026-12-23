package gt.edu.cunoc.enrollment;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

// Las dependencias apuntan hacia adentro: http y persistencia conocen el núcleo, nunca al revés
@AnalyzeClasses(packages = "gt.edu.cunoc.enrollment", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainIsPureJava = noClasses().that().resideInAPackage("..enrollment.domain..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
                    "..enrollment.core..", "..usecases..", "..infrastructure..");

    @ArchTest
    static final ArchRule coreIgnoresHttpAndPersistence = noClasses()
            .that().resideInAnyPackage("..enrollment.core..", "..usecases.*.core..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework.http..",
                    "org.springframework.web..", "org.springframework.data..",
                    "org.springframework.jdbc..", "org.springframework.security..", "jakarta..",
                    "..usecases.*.http..", "..infrastructure..");

    @ArchTest
    static final ArchRule endpointsOnlyReachTheirUseCase = noClasses().that().resideInAPackage("..usecases.*.http..")
            .should().dependOnClassesThat().resideInAnyPackage("..enrollment.domain..", "..enrollment.core..",
                    "..infrastructure..");

    @ArchTest
    static final ArchRule slicesAreIndependent = slices().matching("..usecases.(*)..")
            .should().notDependOnEachOther();
}
