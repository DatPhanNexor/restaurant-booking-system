package com.restaurant.booking;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies Spring Modulith architectural boundaries:
 * - Zero cyclic dependencies between the 11 application modules.
 * - Zero unauthorized access into any business module's internal package.
 * - Strict adherence to explicit @ApplicationModule(allowedDependencies = ...) declarations.
 * - Generates official PlantUML module diagrams and documentation canvas from the actual bytecode.
 */
class ModularityTests {

    private static final ApplicationModules MODULES =
            ApplicationModules.of(RestaurantBookingSystemApplication.class);

    @Test
    void verifiesModularArchitectureAndBoundaries() {
        MODULES.verify();

        assertThat(MODULES.stream().map(m -> m.getIdentifier().toString()))
                .containsExactlyInAnyOrder(
                        "shared",
                        "auth",
                        "restaurant",
                        "messaging",
                        "diningtable",
                        "menu",
                        "reservation",
                        "order",
                        "payment",
                        "notification",
                        "admin"
                );
    }

    @Test
    void generatesSpringModulithArchitectureDocumentation() {
        Path outputDir = Path.of("docs", "architecture", "modulith");
        Documenter.Options options = Documenter.Options.defaults()
                .withOutputFolder(outputDir.toString());

        new Documenter(MODULES, options)
                .writeModulesAsPlantUml()
                .writeIndividualModulesAsPlantUml()
                .writeModuleCanvases();

        assertThat(Files.exists(outputDir.resolve("components.puml"))).isTrue();
    }
}
