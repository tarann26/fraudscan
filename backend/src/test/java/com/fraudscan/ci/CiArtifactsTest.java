package com.fraudscan.ci;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CiArtifactsTest {

    private static final Path PROJECT_ROOT = Paths.get(System.getProperty("user.dir")).getParent();
    private static final Path CI_YML = PROJECT_ROOT.resolve(".github/workflows/ci.yml");
    private static final Path DOCS_DECISIONS = PROJECT_ROOT.resolve("docs/decisions");

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseCiYml() throws IOException {
        Yaml yaml = new Yaml();
        try (FileInputStream fis = new FileInputStream(CI_YML.toFile())) {
            return yaml.load(fis);
        }
    }

    /**
     * SnakeYAML parses the YAML key "on" as boolean true.
     * This helper retrieves the "on" block using either key.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> getOnBlock(Map<String, Object> parsed) {
        Object onBlock = parsed.get("on");
        if (onBlock == null) {
            onBlock = parsed.get(true);
        }
        return (Map<String, Object>) onBlock;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getSteps(Map<String, Object> parsed, String jobName) {
        Map<String, Object> jobs = (Map<String, Object>) parsed.get("jobs");
        Map<String, Object> job = (Map<String, Object>) jobs.get(jobName);
        return (List<Map<String, Object>>) job.get("steps");
    }

    @Test
    void test_ci_yml_valid_yaml() throws IOException {
        assertTrue(Files.exists(CI_YML), "ci.yml must exist");
        Map<String, Object> parsed = parseCiYml();
        assertNotNull(parsed, "ci.yml must parse as valid YAML");
    }

    @Test
    @SuppressWarnings("unchecked")
    void test_ci_yml_has_push_trigger() throws IOException {
        Map<String, Object> parsed = parseCiYml();
        Map<String, Object> on = getOnBlock(parsed);
        assertNotNull(on, "'on' key must exist");
        assertTrue(on.containsKey("push"), "'on.push' trigger must exist");
    }

    @Test
    @SuppressWarnings("unchecked")
    void test_ci_yml_has_pull_request_trigger() throws IOException {
        Map<String, Object> parsed = parseCiYml();
        Map<String, Object> on = getOnBlock(parsed);
        assertNotNull(on, "'on' key must exist");
        Map<String, Object> pr = (Map<String, Object>) on.get("pull_request");
        assertNotNull(pr, "'on.pull_request' trigger must exist");
        List<String> branches = (List<String>) pr.get("branches");
        assertNotNull(branches, "'on.pull_request.branches' must exist");
        assertTrue(branches.contains("main"), "'on.pull_request.branches' must include 'main'");
    }

    @Test
    void test_ci_yml_has_test_job() throws IOException {
        Map<String, Object> parsed = parseCiYml();
        List<Map<String, Object>> steps = getSteps(parsed, "test");
        assertNotNull(steps, "jobs.test must have steps");
        boolean hasMvnTest = steps.stream().anyMatch(step -> {
            Object run = step.get("run");
            return run instanceof String && ((String) run).contains("mvn --batch-mode test");
        });
        assertTrue(hasMvnTest, "jobs.test must contain a step running 'mvn --batch-mode test'");
    }

    @Test
    @SuppressWarnings("unchecked")
    void test_ci_yml_has_docker_build_job() throws IOException {
        Map<String, Object> parsed = parseCiYml();
        Map<String, Object> jobs = (Map<String, Object>) parsed.get("jobs");
        assertTrue(jobs.containsKey("docker-build"), "jobs.docker-build must exist");
        List<Map<String, Object>> steps = getSteps(parsed, "docker-build");
        assertNotNull(steps, "jobs.docker-build must have steps");
        boolean hasDockerBuild = steps.stream().anyMatch(step -> {
            Object run = step.get("run");
            return run instanceof String && ((String) run).contains("docker-compose build");
        });
        assertTrue(hasDockerBuild, "jobs.docker-build must contain a step running 'docker-compose build'");
    }

    @Test
    @SuppressWarnings("unchecked")
    void test_ci_yml_uses_java17() throws IOException {
        Map<String, Object> parsed = parseCiYml();
        List<Map<String, Object>> steps = getSteps(parsed, "test");
        boolean hasJava17 = steps.stream().anyMatch(step -> {
            Object uses = step.get("uses");
            if (uses instanceof String && ((String) uses).startsWith("actions/setup-java")) {
                Map<String, Object> with = (Map<String, Object>) step.get("with");
                if (with != null) {
                    Object javaVersion = with.get("java-version");
                    return "17".equals(String.valueOf(javaVersion));
                }
            }
            return false;
        });
        assertTrue(hasJava17, "jobs.test must use setup-java with java-version: '17'");
    }

    @Test
    @SuppressWarnings("unchecked")
    void test_ci_yml_caches_m2() throws IOException {
        Map<String, Object> parsed = parseCiYml();
        List<Map<String, Object>> steps = getSteps(parsed, "test");
        boolean hasCacheM2 = steps.stream().anyMatch(step -> {
            Object uses = step.get("uses");
            if (uses instanceof String && ((String) uses).startsWith("actions/cache")) {
                Map<String, Object> with = (Map<String, Object>) step.get("with");
                if (with != null) {
                    Object path = with.get("path");
                    return path instanceof String && ((String) path).contains("~/.m2");
                }
            }
            return false;
        });
        assertTrue(hasCacheM2, "jobs.test must contain a cache step with path '~/.m2'");
    }

    @Test
    void test_adr_001_exists_and_has_status() throws IOException {
        Path adr = DOCS_DECISIONS.resolve("ADR-001-postgres-over-aurora-oracle.md");
        assertTrue(Files.exists(adr), "ADR-001 must exist");
        String content = Files.readString(adr);
        assertTrue(content.contains("## Status"), "ADR-001 must contain '## Status'");
    }

    @Test
    void test_adr_002_exists_and_mentions_kafka() throws IOException {
        Path adr = DOCS_DECISIONS.resolve("ADR-002-kafka-over-storm.md");
        assertTrue(Files.exists(adr), "ADR-002 must exist");
        String content = Files.readString(adr);
        assertTrue(content.contains("Kafka"), "ADR-002 must mention 'Kafka'");
    }

    @Test
    void test_adr_003_exists_and_mentions_rest() throws IOException {
        Path adr = DOCS_DECISIONS.resolve("ADR-003-rest-over-graphql.md");
        assertTrue(Files.exists(adr), "ADR-003 must exist");
        String content = Files.readString(adr);
        assertTrue(content.contains("REST"), "ADR-003 must mention 'REST'");
    }

    @Test
    void test_adr_004_exists_and_mentions_redis() throws IOException {
        Path adr = DOCS_DECISIONS.resolve("ADR-004-db-config-over-redis-cache.md");
        assertTrue(Files.exists(adr), "ADR-004 must exist");
        String content = Files.readString(adr);
        assertTrue(content.contains("Redis"), "ADR-004 must mention 'Redis'");
    }

    @Test
    void test_adr_005_exists_and_mentions_kubernetes() throws IOException {
        Path adr = DOCS_DECISIONS.resolve("ADR-005-kubernetes-future.md");
        assertTrue(Files.exists(adr), "ADR-005 must exist");
        String content = Files.readString(adr);
        assertTrue(content.contains("Kubernetes"), "ADR-005 must mention 'Kubernetes'");
    }

    @Test
    void test_all_five_adrs_have_context_and_decision() throws IOException {
        String[] adrFiles = {
            "ADR-001-postgres-over-aurora-oracle.md",
            "ADR-002-kafka-over-storm.md",
            "ADR-003-rest-over-graphql.md",
            "ADR-004-db-config-over-redis-cache.md",
            "ADR-005-kubernetes-future.md"
        };
        for (String filename : adrFiles) {
            Path adr = DOCS_DECISIONS.resolve(filename);
            assertTrue(Files.exists(adr), filename + " must exist");
            String content = Files.readString(adr);
            assertTrue(content.contains("## Context"), filename + " must contain '## Context'");
            assertTrue(content.contains("## Decision"), filename + " must contain '## Decision'");
        }
    }
}
