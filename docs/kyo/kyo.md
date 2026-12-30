---
layout: default
title: kyo
nav_order: 5
---

# kyo: getting started

`kyo` wraps `ce`'s ops at [Kyo](https://getkyo.io/)'s direct style (via `kyo-core`/`kyo-cats`), for Kyo-based test suites. It's Scala 3 only, and needs Scala 3.8.4 or newer -- kyo-core's own classfiles require it.

<!-- x-release-please-start-version -->
```scala
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-kyo" % "0.1.1" % Test
```
<!-- x-release-please-end-version -->

Produce a message, then consume it back, against a real `KafkaContainer`:

```scala mdoc
import cats.effect.unsafe.implicits.global
import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.kyo.ops.KyoTestContainersKafka
import com.dimafeng.testcontainers.KafkaContainer
import kyo._

val container = KafkaContainer.Def().start()
implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(container.bootstrapServers)

def run[A](v: => A < (Abort[Throwable] & Async)): A = Cats.run(v).unsafeRunSync()

val received = run(for {
  _        <- KyoTestContainersKafka.publishToKafka("my-topic", "key", "value")
  received <- KyoTestContainersKafka.consumeFirstKeyedMessageFrom[String, String]("my-topic")
} yield received)

received
```

```scala mdoc:invisible
container.stop()
```

`Cats.run` bridges Kyo's own effect type into `cats.effect.IO`, which `unsafeRunSync()` then runs -- the same run boundary `kyo`'s own test suite uses.

See the [API reference](api/kyo/index.html) for every other method. kyo's reference is built separately from core/ce/zio's (a different Scala version), so it's its own tree rather than merged into the main one.
