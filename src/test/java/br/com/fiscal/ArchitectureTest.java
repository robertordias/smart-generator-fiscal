package br.com.fiscal;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Guardrails for the MVC boundaries, without an additional architecture-test dependency. */
@Tag("unit")
class ArchitectureTest {
    private static final Path ROOT = Path.of("src/main/java/br/com/fiscal");

    private List<Path> sources(String layer) throws IOException {
        try (var files = Files.walk(ROOT.resolve(layer))) {
            return files.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    private void forbid(String layer, String... dependencies) throws IOException {
        var files = sources(layer);
        assertFalse(files.isEmpty(), "Missing layer: " + layer);
        for (var file : files) {
            String source = Files.readString(file);
            for (String dependency : dependencies) {
                assertFalse(
                        source.contains(dependency), file + " must not depend on " + dependency);
            }
        }
    }

    @Test
    void controllersDelegatePersistenceAndTransactions() throws IOException {
        forbid(
                "controller",
                "br.com.fiscal.repository.",
                "org.springframework.jdbc.",
                "java.sql.",
                "javax.sql.",
                "@Transactional");
    }

    @Test
    void servicesAndModelsHaveNoDependencyOnHttpControllersOrJdbc() throws IOException {
        forbid(
                "service",
                "br.com.fiscal.controller.",
                "org.springframework.jdbc.",
                "java.sql.",
                "javax.sql.",
                "org.springframework.web.bind.annotation.");
        forbid(
                "model",
                "br.com.fiscal.controller.",
                "br.com.fiscal.service.",
                "br.com.fiscal.repository.",
                "org.springframework.jdbc.");
        forbid(
                "domain",
                "br.com.fiscal.controller.",
                "br.com.fiscal.service.",
                "br.com.fiscal.repository.");
    }

    @Test
    void repositoriesDoNotCallServicesOrAcceptArbitrarySql() throws IOException {
        forbid("repository", "br.com.fiscal.service.", "br.com.fiscal.controller.");
        for (var file : sources("repository")) {
            // Query construction stays private; public methods accept domain filters and values.
            assertFalse(
                    Files.readString(file).matches("(?s).*public [^{;]+\\(String sql[,)].*"),
                    file + " must expose domain operations instead of arbitrary SQL");
        }
    }

    @Test
    void dtoContractsStayIndependentOfInternalModelsAndHttpFramework() throws IOException {
        for (String layer : List.of("dto/request", "dto/response")) {
            forbid(
                    layer,
                    "br.com.fiscal.model.",
                    "br.com.fiscal.domain.",
                    "br.com.fiscal.service.",
                    "br.com.fiscal.repository.",
                    "br.com.fiscal.controller.",
                    "org.springframework.");
        }
        for (String layer : List.of("service", "repository", "model", "domain")) {
            forbid(layer, "br.com.fiscal.dto.");
        }
    }
}
