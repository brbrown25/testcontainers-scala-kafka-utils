---
layout: default
title: testcontainers-scala-kafka-utils
nav_order: 1
---

# testcontainers-scala-kafka-utils

Kafka test helpers for [testcontainers-scala](https://github.com/testcontainers/testcontainers-scala): produce and consume messages against a real, containerized broker with a few one-line calls.

Four modules publish to Maven Central, each matching a different effect system:

- **[core](core.html)** -- plain, synchronous, no effect system required.
- **[ce](ce.html)** -- cats-effect / fs2-kafka, `F[_]: Async`.
- **[zio](zio.html)** -- ZIO's `Task`, via zio-interop-cats.
- **[kyo](kyo/kyo.html)** -- Kyo's direct style, via kyo-core/kyo-cats.

Each getting-started page below is compiler- and container-checked: the code you see actually ran against a real Kafka container when this site was built, the same way this project's own test suite does.

- [core: getting started](core.html)
- [ce: getting started](ce.html)
- [zio: getting started](zio.html)
- [kyo: getting started](kyo/kyo.html)
- [API reference (core/ce/zio)](api/index.html)
- [API reference (kyo)](api/kyo/index.html)

See the [README](https://github.com/brbrown25/testcontainers-scala-kafka-utils) for install snippets and [CONTRIBUTING.md](https://github.com/brbrown25/testcontainers-scala-kafka-utils/blob/main/CONTRIBUTING.md) for building this project locally.
