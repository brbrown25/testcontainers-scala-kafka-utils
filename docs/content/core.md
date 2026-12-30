---
layout: default
title: core
nav_order: 2
---

# core: getting started

`core` is synchronous and built directly on the raw Java Kafka client -- no fs2, no cats-effect, no ZIO, no Kyo. Reach for this if your tests don't already run in an effect system.

<!-- x-release-please-start-version -->
```scala
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-core" % "0.1.1" % Test
```
<!-- x-release-please-end-version -->

Produce a message, then consume it back, against a real `KafkaContainer`:

```scala mdoc
import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.ops.Serdes._
import com.bbrownsound.kafka.ops.TestContainersKafka
import com.dimafeng.testcontainers.KafkaContainer

val container = KafkaContainer.Def().start()
implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(container.bootstrapServers)

TestContainersKafka.publishToKafka("my-topic", "key", "value")
val received = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String]("my-topic")

received
```

```scala mdoc:invisible
container.stop()
```

The `ops.Serdes` import brings `String`'s `Serializer`/`Deserializer` into implicit scope -- the raw Java serde interfaces have no companion-object implicit the way fs2-kafka's own typeclasses do. `core`'s `ops` package also exposes `ProducerOps`/`ConsumerOps`/`AdminOps` as traits, for mixing into a test class instead of calling through the `TestContainersKafka` object.

See the [API reference](api/index.html) for every other method (batch produce, consume-with-timeout, topic administration, and the raw `producer`/`consumer`/`adminClient` escape hatches).
