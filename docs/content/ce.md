---
layout: default
title: ce
nav_order: 3
---

# ce: getting started

`ce` is an `F[_]: Async` layer on [fs2-kafka](https://fd4s.github.io/fs2-kafka/), for projects already on cats-effect. It depends on `core` for the config type, and also exposes `Unsafe*` variants that forward to `core`'s synchronous calls for the rare test that wants a blocking call without threading an effect through.

<!-- x-release-please-start-version -->
```scala
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-ce" % "0.1.1" % Test
```
<!-- x-release-please-end-version -->

Produce a message, then consume it back, against a real `KafkaContainer`:

```scala mdoc
import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.dimafeng.testcontainers.KafkaContainer

val container = KafkaContainer.Def().start()
implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(container.bootstrapServers)

val program = for {
  _        <- TestContainersKafka.publishToKafka[IO, String, String]("my-topic", "key", "value")
  received <- TestContainersKafka.consumeFirstKeyedMessageFrom[IO, String, String]("my-topic")
} yield received

program.unsafeRunSync()
```

```scala mdoc:invisible
container.stop()
```

Every method here is polymorphic in `F[_]: Async` -- the snippet above runs it at `cats.effect.IO` via `unsafeRunSync()`, but the same calls work unmodified under any other `Async` instance.

See the [API reference](api/index.html) for every other method, and `UnsafeTestContainersKafka` for the blocking forwards into `core`.
