# Contributing

Thanks for considering a contribution to testcontainers-scala-kafka-utils. This document should
be enough on its own to get you from a clean checkout to a passing local build and test run.

## Prerequisites

- **A JDK.** Which one depends on what you're building/testing:
  - `core` and `ce` build and test fine under JDK 11 or 17 on Scala 2; Scala 3 needs JDK 17+.
  - `zio` needs **JDK 17+** -- some of zio's own classfiles are compiled at a newer bytecode
    target (class file version 61) and fail to load (`UnsupportedClassVersionError`) on JDK 11.
  - `kyo` needs **JDK 25+** -- kyo-core's classfiles target class file version 69, newer than
    JDK 17 (or even JDK 21) can load. kyo also only cross-builds against Scala 3.8.4 (see
    "Testing kyo" below), not the `3.9.0` used by the rest of the build.
  - If you only have one JDK installed, make it JDK 25 -- it can run everything above; JDK 17
    cannot run kyo's tests.
- **Docker, running locally.** The test suites spin up real containers via testcontainers-scala
  (a `KafkaContainer` per test class) -- there's no mocked-out Docker path.
  - Some Docker versions raise their minimum accepted API version past what this project's
    testcontainers dependency defaults to (see
    [testcontainers/testcontainers-java#11212](https://github.com/testcontainers/testcontainers-java/issues/11212)).
    If `*/test` fails with a Docker API-version error, add this override before running tests:
    ```
    echo 'api.version=1.44' > ~/.docker-java.properties
    ```
    (CI applies the same workaround unconditionally -- see
    `.github/workflows/_build-test.yml`.)
  - If you're using Docker Desktop, Colima, or anything else that doesn't expose the default
    `unix:///var/run/docker.sock`, make sure `DOCKER_HOST` points at your actual socket (e.g.
    `export DOCKER_HOST=unix://$HOME/.colima/default/docker.sock` for Colima) so
    testcontainers-java can find the daemon.

## Building and testing

```
sbt compile
```

compiles everything under the default Scala version (2.13.18).

Each module is tested independently (this also matches how CI is split):

```
sbt core/test
sbt ce/test
sbt zio/test
```

`kyo` is special-cased: kyo-core only publishes for Scala 3, and specifically for 3.8.4 (not
the 3.9.0 the rest of the build cross-builds against) -- `3.8.4` isn't listed in `core`/`ce`'s
`crossScalaVersions` on purpose, so that it doesn't leak into their own cross-publish and collide
with kyo's Maven coordinate. Reach it with an explicit `set`, not `++`, since `++` silently falls
back to a project's listed `crossScalaVersions` when the requested version isn't one of them:

```
sbt 'set ThisBuild / scalaVersion := "3.8.4"' kyo/test
```

That `set` reassigns `scalaVersion` directly, which also rebuilds `core` and `ce` fresh under
3.8.4 within that one invocation (kyo depends on both) -- the main build's separate 3.9.0 job is
unaffected.

### Formatting and lint checks

Before opening a PR, run:

```
sbt checkAll
```

(an alias for `scalafixAll --check; scalafmtSbtCheck; scalafmtCheckAll`). If it fails, auto-fix
with:

```
sbt fix fmt
```

(an alias for `scalafixAll; scalafmtSbt; scalafmtAll`), then re-run `sbt checkAll` to confirm
it's clean.

## Commit and PR conventions

- Commit subjects follow conventional-commit style: `feat: ...`, `fix: ...`, `chore: ...`,
  `docs: ...`, `test: ...`, optionally scoped (`feat(core,ce): ...`, `fix(ci): ...`). This repo
  uses [release-please](https://github.com/googleapis/release-please) to cut releases and
  generate changelogs from these subjects, so the convention isn't just cosmetic.
  - A breaking change is marked either with a `!` right after the type/scope (e.g.
    `feat(core,ce)!: split core into a neutral core + a cats-effect (ce) module`) or a
    `BREAKING CHANGE:` footer in the commit body -- release-please reads both to decide the next
    version bump.
- Don't hand-edit dependency versions in a way that fights the existing automation:
  - Scala/sbt library dependency versions (`build.sbt`, `project/Dependencies.scala`, plugin
    versions, etc.) are kept current by [Scala Steward](https://github.com/scala-steward-org/scala-steward)
    (see `.scala-steward.conf`), which opens its own PRs.
  - GitHub Actions version pins (the `uses: foo@vN` lines in `.github/workflows/*.yml`) are kept
    current by Dependabot instead (see `.github/dependabot.yml`) -- Scala Steward has no
    GitHub Actions ecosystem.
  - A manual dependency bump is still fine when it's needed to unblock other work (e.g. pulling
    in a fix), just expect either bot to later propose the same bump again if it's since moved
    further.

## Branch/PR flow

Small fixes can go straight to a PR against `main` -- no separate tracking issue or discussion
required first. CI (`.github/workflows/pr-checks.yml`, which runs the same
`_build-test.yml` jobs described above) must pass before a PR can be merged.
