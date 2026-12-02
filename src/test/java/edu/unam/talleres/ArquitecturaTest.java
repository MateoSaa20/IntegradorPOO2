package edu.unam.talleres;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ArquitecturaTest {

    private final JavaClasses clases = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("edu.unam.talleres");

    @Test
    void noDebeHaberCiclosEntrePaquetes() {
        ArchRule regla = slices()
                .matching("edu.unam.talleres.(*)..")
                .should().beFreeOfCycles();

        regla.check(clases);
    }

    @Test
    void debeRespetarDependenciasEntreCapas() {
        ArchRule regla = layeredArchitecture()
                .consideringAllDependencies()
                .layer("Controlador").definedBy("..controlador..")
                .layer("Servicio").definedBy("..servicio..")
                .layer("Modelo").definedBy("..modelo..")
                .layer("Repositorio").definedBy("..repositorio..")
                .layer("Dto").definedBy("..dto..")

                .whereLayer("Controlador").mayNotBeAccessedByAnyLayer()
                .whereLayer("Servicio").mayOnlyBeAccessedByLayers("Controlador")
                .whereLayer("Repositorio").mayOnlyBeAccessedByLayers("Servicio")
                .whereLayer("Dto").mayOnlyBeAccessedByLayers("Controlador", "Servicio")
                .whereLayer("Modelo").mayOnlyBeAccessedByLayers("Servicio", "Repositorio", "Controlador", "Dto");

        regla.check(clases);
    }
}