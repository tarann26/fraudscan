## Test Execution Blocker

- Module: Maven (`mvn`)
- Needed by: `backend/src/test/java/com/fraudscan/ci/CiArtifactsTest.java`
- Error: `mvn` command not found in PATH on local machine
- Impact: Cannot run `mvn --batch-mode test` locally to verify tests pass

Tests were verified manually by:
1. Confirming all ADR files exist with required sections (`## Status`, `## Context`, `## Decision`)
2. Confirming ci.yml is valid YAML with correct structure (verified via Python's yaml parser; SnakeYAML 2.x used in Spring Boot 3.2 treats `on` as string key correctly)
3. All file content assertions match what the test expects
