# testcontainers-scala-kafka-utils

[![Maven Central (core)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-core_2.13?label=maven%20central%20%28core%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-core_2.13)
[![Maven Central (ce)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-ce_2.13?label=maven%20central%20%28ce%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-ce_2.13)
[![Maven Central (zio)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-zio_2.13?label=maven%20central%20%28zio%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-zio_2.13)
[![Maven Central (kyo)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-kyo_3?label=maven%20central%20%28kyo%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-kyo_3)
[![Snapshots](https://img.shields.io/badge/snapshots-Sonatype%20Central-green)](https://central.sonatype.com/repository/maven-snapshots/)
[![CI](https://github.com/brbrown25/testcontainers-scala-kafka-utils/actions/workflows/ci.yml/badge.svg)](https://github.com/brbrown25/testcontainers-scala-kafka-utils/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/brbrown25/testcontainers-scala-kafka-utils/graph/badge.svg)](https://codecov.io/gh/brbrown25/testcontainers-scala-kafka-utils)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://opensource.org/licenses/MIT)
[![GitHub release](https://img.shields.io/github/v/release/brbrown25/testcontainers-scala-kafka-utils)](https://github.com/brbrown25/testcontainers-scala-kafka-utils/releases)

Kafka test helpers for [testcontainers-scala](https://github.com/testcontainers/testcontainers-scala), in the spirit of [embedded-kafka](https://github.com/embeddedkafka/embedded-kafka): produce and consume messages against a real, containerized broker with a few one-line calls, instead of hand-rolling a `KafkaProducer`/`KafkaConsumer` in every test.

## Install

Pick the module that matches how you already work. All four publish for Scala 2.12, 2.13, and 3 (kyo is 3-only, since kyo-core itself is).

<!-- x-release-please-start-version -->
```scala
// core: plain, synchronous, no effect system required
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-core" % "0.1.1" % Test

// ce: cats-effect / fs2-kafka, F[_]: Async
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-ce" % "0.1.1" % Test

// zio
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-zio" % "0.1.1" % Test

// kyo (Scala 3 only)
libraryDependencies += "com.bbrownsound" %% "testcontainers-scala-kafka-utils-kyo" % "0.1.1" % Test
```
<!-- x-release-please-end-version -->

(See the badges above for the current version -- `0.1.0` is this project's first stable release.)

## Which module do I want?

- **`core`** -- synchronous calls on the raw Java Kafka client. No fs2, no cats-effect, no ZIO, no Kyo: just `KafkaProducer`/`KafkaConsumer`/`Admin` under the hood. Reach for this if your tests don't already run in an effect system, or you want the smallest possible dependency footprint.
- **`ce`** -- an `F[_]: Async` layer on [fs2-kafka](https://fd4s.github.io/fs2-kafka/), for projects already on cats-effect. Also exposes `Unsafe*` variants that forward to `core`'s synchronous calls, for the rare test that wants a blocking call without threading an effect through.
- **`zio`** -- wraps `ce`'s ops at ZIO's `Task` (via [zio-interop-cats](https://github.com/zio/interop-cats)), for ZIO-based test suites.
- **`kyo`** -- wraps `ce`'s ops at [Kyo](https://getkyo.io/)'s direct style (via `kyo-core`/`kyo-cats`), for Kyo-based test suites.

## Example (`core`)

```scala
import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.ops.Serdes._
import com.bbrownsound.kafka.ops.TestContainersKafka
import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import munit.FunSuite

class ExampleSpec extends FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  test("produce then consume a message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      TestContainersKafka.publishToKafka("my-topic", "key", "value")
      val received = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String]("my-topic")
      assertEquals(received, ("key", "value"))
    }
  }
}
```

The same shape works for `ce` (`F[_]`-returning methods, run with your `IORuntime`), `zio` (`ZIO` effects via `ZioTestContainersKafka`), and `kyo` (`KyoTestContainersKafka`) -- each module's own `ops` package mirrors `core`'s method names.

More: the [docs site](https://brbrown25.github.io/testcontainers-scala-kafka-utils/) has a compiler- and container-checked getting-started page per module, plus an [API reference](https://brbrown25.github.io/testcontainers-scala-kafka-utils/api/index.html) for everything not covered above.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for build/test prerequisites (this project's test suite needs real Docker) and the conventions this repo follows.

## License

[MIT](LICENSE)
