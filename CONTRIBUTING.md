# Contributing to code-similarity

Thanks for contributing to `code-similarity`.

## Prerequisites

- **JDK 17 or 21** (any JDK supported by the bundled Gradle 9.4.0 wrapper `./gradlew`, or `gradlew.bat` on Windows; JDK 17+). CI runs on JDK 17 and JDK 21.
- Production sources compile with `options.release = 11` (Java 11 bytecode), so avoid Java 12+ language features or standard library APIs.

## Running Checks

Run tests and verification checks before opening a pull request:

```bash
./gradlew check
```

To build the library JAR locally:

```bash
./gradlew jar
```

(CI runs `./gradlew --no-daemon check` on JDK 17 and JDK 21.)

## Style and Conventions

- Follow `.editorconfig`:
  - UTF-8 encoding
  - LF line endings (`\n`)
  - Final newline at end of file
  - No trailing whitespace
  - 4-space indentation for `*.java`
  - 2-space indentation for `*.yml` / `*.yaml`
- Keep `src/main` free of runtime third-party dependencies.
- Keep `src/main` readable and compact; this repository serves both as a lightweight library and an educational reference.

## Commits and Pull Requests

- Use [Conventional Commits](https://www.conventionalcommits.org/) prefixes (for example: `feat:`, `fix:`, `docs:`, `test:`, `chore:`, `ci:`).
- Keep pull requests small and focused on a single change.
- Include unit tests under `src/test` for bug fixes and behavior changes.

## License

By contributing, you agree that your contributions will be licensed under the repository's [Apache-2.0](LICENSE) license.
