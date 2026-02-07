## Blocker 1: Missing H2 Embedded Database Dependency

- **Module:** `com.h2database:h2`
- **Needed by:** `backend/src/test/java/com/fraudscan/repository/RepositoryLayerTest.java`
- **Error:** `Failed to replace DataSource with an embedded database for tests. If you want an embedded database please put a supported one on the classpath`
- **Fix:** Add to `pom.xml` test scope:
  ```xml
  <dependency>
      <groupId>com.h2database</groupId>
      <artifactId>h2</artifactId>
      <scope>test</scope>
  </dependency>
  ```
- **Impact:** The 7 `@DataJpaTest` integration tests in `RepositoryLayerTest` cannot run.
  The 3 entity/enum unit tests in `EntityModelTests` (same file, no Spring context) are not affected.

## Blocker 2: Missing Jakarta Validation Dependency (Cross-Task)

- **Module:** `jakarta.validation` / `jakarta.validation.constraints`
- **Needed by:** `backend/src/main/java/com/fraudscan/api/AlertController.java` and `ClaimRequest.java` (created by another task)
- **Error:** `package jakarta.validation does not exist`, `package jakarta.validation.constraints does not exist`
- **Fix:** Add to `pom.xml`:
  ```xml
  <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-validation</artifactId>
  </dependency>
  ```
- **Impact:** Maven compilation fails for ALL source files, so no tests can run at all (including task-2 tests).
  This is from another parallel task's files that task-2 cannot modify.
