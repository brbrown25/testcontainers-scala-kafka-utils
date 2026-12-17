# Security Policy

## Reporting a vulnerability

Please report security vulnerabilities using GitHub's private vulnerability reporting, rather
than filing a public issue:

https://github.com/brbrown25/testcontainers-scala-kafka-utils/security/advisories/new

This project doesn't have a dedicated security email, so the advisory form above is the
preferred and only reporting channel. You should receive an acknowledgement within a few days.

## Scope

This project is a thin set of testcontainers-scala helpers for testing against a real Kafka
broker, built on top of Docker/testcontainers-java and several actively-developed Scala
libraries (fs2-kafka, cats-effect, ZIO, Kyo). Vulnerabilities in this project's own code are in
scope, as are dependency CVEs that affect it.

Note that dependency updates (and therefore most CVE fixes) are already tracked automatically:
Scala/sbt library dependencies by [Scala Steward](https://github.com/scala-steward-org/scala-steward)
(`.scala-steward.conf`), and GitHub Actions version pins by
[Dependabot](https://docs.github.com/en/code-security/dependabot) (`.github/dependabot.yml`). If
you notice a dependency CVE that isn't showing up as a pending PR from either of those, please
still report it via the advisory link above.

## Supported versions

As a pre-1.0 project under active development, only the latest released version is supported.
Please upgrade before reporting an issue if you're not already on the latest release.
