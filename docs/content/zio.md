---
layout: default
title: zio
nav_order: 4
---

# zio: getting started

`zio` wraps `ce`'s ops at ZIO's `Task` (via [zio-interop-cats](https://github.com/zio/interop-cats)), for ZIO-based test suites.

<!-- x-release-please-start-version -->
```scala
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-zio" % "0.1.1" % Test
```
<!-- x-release-please-end-version -->

Produce a message, then consume it back, against a real `KafkaContainer`:

```scala mdoc
import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.zio.ops.ZioTestContainersKafka
import com.dimafeng.testcontainers.KafkaContainer
import zio._
import zio.interop.catz._

val container = KafkaContainer.Def().start()
implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(container.bootstrapServers)

val program = for {
  _        <- ZioTestContainersKafka.publishToKafka("my-topic", "key", "value")
  received <- ZioTestContainersKafka.consumeFirstKeyedMessageFrom[String, String]("my-topic")
} yield received

Unsafe.unsafe(implicit unsafe => Runtime.default.unsafe.run(program).getOrThrowFiberFailure())
```

```scala mdoc:invisible
container.stop()
```

`ZioTestContainersKafka.configLayer` lifts a `TestContainersKafkaConfig` into a `ZLayer`, for callers who want it provided via ZIO's environment rather than as an implicit parameter.

See the [API reference](api/index.html) for every other method.
