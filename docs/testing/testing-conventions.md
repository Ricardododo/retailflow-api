# Testing Conventions

## Test Structure

Tests are located under `src/test/java`, following the same package structure as the production code whenever they target a specific component.

General application and configuration tests can be placed directly under `com.retailflow`.

## Naming Conventions

- Test classes must end with `Test` (e.g. `MockitoConfigurationTest`).
- Test methods should follow the pattern `shouldExpectedBehaviorWhenCondition`.
- Test method names should clearly describe the expected behavior.

## Testing Tools

- **JUnit 5:** test execution and assertions.
- **Mockito:** mocking and verification of dependencies.
- **Maven Wrapper:** running the automated test suite.

## Scope

The current testing infrastructure establishes the foundation for future automated tests.

Business functionality tests and full PostgreSQL integration tests are outside the scope of this stage.