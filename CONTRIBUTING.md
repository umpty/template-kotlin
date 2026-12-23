# Contributing

This project follows the [umpty handbook](https://github.com/umpty/handbook). Read `process.md` there before the first change.

```sh
make check
```

runs everything CI runs: lint, tests with coverage, dependency audit. `make fmt` formats. A change is ready when `make check` passes.

After every change to a dependency or a plugin run `make lock`. It rewrites the lockfiles and the checksums in `gradle/verification-metadata.xml`, and the build fails until it has run.

## Requirements

- Java 8 or newer to start the Gradle wrapper. Gradle downloads itself and the JDK pinned in `gradle/gradle-daemon-jvm.properties`
- make, curl and perl
- `make setup` installs the remaining tools into `.tools`
