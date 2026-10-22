package es.ua.si12.mantenimiento;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Reglas de arquitectura modular (research R2, R9). Se excluyen las pruebas: pueden preparar
 * datos con repositorios de otros módulos.
 */
@AnalyzeClasses(packages = "es.ua.si12.mantenimiento", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaModularTest {

    private static final String RAIZ = "es.ua.si12.mantenimiento";
    private static final String[] MODULOS = {
        "usuarios", "activos", "planes", "ordenes", "ejecucion", "averias", "indicadores"
    };

    /** Q13 / principio II: los repositorios de cada módulo solo se usan desde ese módulo. */
    @ArchTest
    static void q13_principioII_repositoriosSoloDesdeSuModulo(JavaClasses clases) {
        for (String modulo : MODULOS) {
            noClasses()
                    .that().resideOutsideOfPackage(RAIZ + "." + modulo + "..")
                    .should().dependOnClassesThat().resideInAPackage(RAIZ + "." + modulo + ".repositorio..")
                    .as("Principio II: nadie fuera de '" + modulo + "' usa sus repositorios")
                    .allowEmptyShould(true)
                    .check(clases);
        }
    }

    /** Q13 / principio III: los controladores (..web..) no dependen de repositorios. */
    @ArchTest
    static final ArchRule q13_principioIII_controladoresSinRepositorios = noClasses()
            .that().resideInAPackage("..web..")
            .should().dependOnClassesThat().resideInAPackage("..repositorio..")
            .as("Principio III: los controladores solo delegan en servicios")
            .allowEmptyShould(true);

    /** R9: los servicios no forman ciclos entre módulos. */
    @ArchTest
    static final ArchRule r9_serviciosSinCiclos = slices()
            .matching(RAIZ + ".(*).servicio..")
            .should().beFreeOfCycles()
            .as("R9: grafo de servicios acíclico")
            .allowEmptyShould(true);

    /** R9: también dentro de indicadores (historico y fiabilidad tienen su propio paquete servicio). */
    @ArchTest
    static final ArchRule r9_serviciosDeIndicadoresSinCiclos = slices()
            .matching(RAIZ + ".(*).(*).servicio..")
            .should().beFreeOfCycles()
            .as("R9: grafo de servicios de indicadores acíclico")
            .allowEmptyShould(true);
}
