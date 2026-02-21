# Jimbot - Discord Bot for Clash of Clans

Jimbot is a Discord bot for managing Clash of Clans gaming communities. It provides features for managing clan members, checking player stats, and handling server roles based on in-game information.

## Automated Tests

This project includes automated tests to ensure everything works correctly in all scenarios. The tests are organized into several categories:

### Database Tests
- `UserServiceTest`: Tests for user data storage and retrieval
- `ServerLogServiceTest`: Tests for server log storage and retrieval

### Command Parsing Tests
- `CommandParsingTest`: Tests for command parsing functionality

### Helper Function Tests
- `TextDataTest`: Tests for text data helper functions

## Running Tests

To run all tests, use the following command:

```bash
./gradlew test
```

To run a specific test class, use:

```bash
./gradlew test --tests "com.jimmy.database.UserServiceTest"
./gradlew test --tests "com.jimmy.database.ServerLogServiceTest"
./gradlew test --tests "com.jimmy.CommandParsingTest"
./gradlew test --tests "com.jimmy.TextDataTest"
```

## Test Implementation Details

### Database Tests
The database tests use an in-memory H2 database instead of the production PostgreSQL database. This allows tests to run quickly without affecting production data. The `TestDatabaseFactory` class handles setting up the test database.

### Command Parsing Tests
The command parsing tests use a simplified version of the `paramExtract` function that doesn't depend on Discord objects. This allows testing the command parsing logic without needing to mock Discord's API.

### Helper Function Tests
The helper function tests test utility functions like `injectEmoji` and `reqsInjection` that are used throughout the codebase.

## Adding New Tests

When adding new features to the bot, it's important to add corresponding tests. Here are some guidelines:

1. **Database Tests**: For new database tables or services, create a test class similar to `UserServiceTest` or `ServerLogServiceTest`.
2. **Command Tests**: For new commands, add test cases to `CommandParsingTest` or create a new test class if needed.
3. **Helper Function Tests**: For new helper functions, add test cases to `TextDataTest` or create a new test class if needed.

## Test Coverage

The tests aim to cover the main functionality of the bot, including:
- Database operations
- Command parsing
- Helper functions

However, some parts of the codebase that interact directly with Discord's API are not covered by unit tests. These would require integration tests with a mock Discord server, which is beyond the scope of the current test suite.