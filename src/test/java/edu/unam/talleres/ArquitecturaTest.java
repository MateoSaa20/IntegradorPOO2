package edu.unam.talleres;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.time.LocalDate;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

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

    /**
     * ADR-009 y C-005: las entidades y los servicios no leen el reloj del sistema. La fecha actual
     * llega siempre como parámetro, calculada en el servicio con el Clock inyectado
     * (America/Argentina/Buenos_Aires). La regla prohíbe solo la llamada sin argumentos, que es la
     * que no se puede probar de forma determinista; LocalDate.now(clock) sigue permitido.
     */
    @Test
    void lasEntidadesYServiciosNoDebenLeerElRelojDelSistema() {
        ArchRule regla = noClasses()
                .that().resideInAnyPackage("..modelo..", "..servicio..")
                .should().callMethod(LocalDate.class, "now");

        regla.check(clases);
    }
}