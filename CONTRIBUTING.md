# Contributing

This project follows the [umpty handbook](https://github.com/umpty/handbook). Read `process.md` there before the first change.

```sh
make check
```

runs everything CI runs: lint, tests with coverage, dependency audit. `make fmt` formats. A change is ready when `make check` passes.

After every change to a dependency or a plugin run `make lock`. It rewrites the lockfiles and the checksums in `gradle/verification-metadata.xml`, and `make lint` fails until it has run.

Dependabot does not write the checksums, so its Gradle pull requests stay red until someone finishes them:

```sh
gh pr checkout <number>
make lock && make check
git commit --all --message "Update checksums" && git push
```

`make audit` checks the license of everything that ships. A package without readable license data is looked up by hand and recorded in `gradle/licenses.json`, as `"group:name:version": "SPDX expression"`.

## Requirements

- Java 8 or newer to start the Gradle wrapper. Gradle downloads itself and the JDK pinned in `gradle/gradle-daemon-jvm.properties`
- make, bash, curl, jq and perl
- `make setup` installs the remaining tools into `.tools`
