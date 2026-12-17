package com.bbrownsound.kafka.kyo.ops

import cats.effect.IO
import fs2.kafka.Deserializer
import fs2.kafka.KafkaConsumer
import kyo._

import scala.concurrent.duration.DurationInt
import scala.concurrent.duration.FiniteDuration

import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.types._

/**
 * A direct-style forward of [[com.bbrownsound.kafka.ce.ops.ConsumerOps]]: every method calls ce's
 * `F[_]: Async` ops instantiated at `cats.effect.IO`, then lifts the resulting `IO[A]` into Kyo's
 * effect row with `kyo-cats`'s `Cats.get` -- no fs2-kafka wiring is duplicated.
 */
trait ConsumerOps {

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeFirstStringMessageFrom]], lifted into Kyo's effect row via `IO`. */
  def consumeFirstStringMessageFrom(
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): String < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.consumeFirstStringMessageFrom[IO](topic, autoCommit, timeout, consumerProperties))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeNumberStringMessagesFrom]], lifted into Kyo's effect row via `IO`. */
  def consumeNumberStringMessagesFrom(
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): List[String] < (Abort[Throwable] & Async) =
    Cats.get(
      TestContainersKafka.consumeNumberStringMessagesFrom[IO](topic, number, autoCommit, timeout, consumerProperties)
    )

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeFirstMessageFrom]], lifted into Kyo's effect row via `IO`. */
  def consumeFirstMessageFrom[V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[IO, V]): V < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.consumeFirstMessageFrom[IO, V](topic, autoCommit, timeout, consumerProperties))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeFirstKeyedMessageFrom]], lifted into Kyo's effect row via `IO`. */
  def consumeFirstKeyedMessageFrom[K, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V]
  ): (K, V) < (Abort[Throwable] & Async) =
    Cats.get(
      TestContainersKafka.consumeFirstKeyedMessageFrom[IO, K, V](topic, autoCommit, timeout, consumerProperties)
    )

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeNumberMessagesFrom]], lifted into Kyo's effect row via `IO`. */
  def consumeNumberMessagesFrom[V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[IO, V]): List[V] < (Abort[Throwable] & Async) =
    Cats.get(
      TestContainersKafka.consumeNumberMessagesFrom[IO, V](topic, number, autoCommit, timeout, consumerProperties)
    )

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeNumberKeyedMessagesFrom]], lifted into Kyo's effect row via `IO`. */
  def consumeNumberKeyedMessagesFrom[K, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V]
  ): List[(K, V)] < (Abort[Throwable] & Async) =
    Cats.get(
      TestContainersKafka
        .consumeNumberKeyedMessagesFrom[IO, K, V](topic, number, autoCommit, timeout, consumerProperties)
    )

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeNumberMessagesFromTopics]], lifted into Kyo's effect row via `IO`. */
  def consumeNumberMessagesFromTopics[V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    valueDeserializer: Deserializer[IO, V]
  ): Map[String, List[V]] < (Abort[Throwable] & Async) =
    Cats.get(
      TestContainersKafka
        .consumeNumberMessagesFromTopics[IO, V](topics, number, autoCommit, timeout, consumerProperties)
    )

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ConsumerOps.consumeNumberKeyedMessagesFromTopics]], lifted into Kyo's effect row via `IO`. */
  def consumeNumberKeyedMessagesFromTopics[K, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V]
  ): Map[String, List[(K, V)]] < (Abort[Throwable] & Async) =
    Cats.get(
      TestContainersKafka
        .consumeNumberKeyedMessagesFromTopics[IO, K, V](topics, number, autoCommit, timeout, consumerProperties)
    )

  /**
   * Run `body` with the consumer; the Kyo->IO run boundary is crossed only here, at the edge of
   * this call, same as ce's `Unsafe*` trait crosses to `IO` only once per call.
   */
  def withConsumer[K, V, T](body: KafkaConsumer[IO, K, V] => T < (Abort[Throwable] & Async))(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V]
  ): T < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.withConsumer[IO, K, V, T](consumer => Cats.run(body(consumer))))
}

object ConsumerOps extends ConsumerOps
