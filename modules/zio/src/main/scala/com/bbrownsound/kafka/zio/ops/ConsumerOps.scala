package com.bbrownsound.kafka.zio.ops

import fs2.kafka.Deserializer
import fs2.kafka.KafkaConsumer
import zio._
import zio.interop.catz._

import scala.concurrent.duration.FiniteDuration

import java.util.concurrent.TimeUnit.SECONDS

import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.types._

/**
 * A ZIO-idiomatic forward of [[com.bbrownsound.kafka.ce.ops.ConsumerOps]], specialized to ZIO's `Task`.
 * `zio.interop.catz._` supplies the `cats.effect.Async[Task]` instance ce's `F[_]: Async` ops need,
 * so every method here is a one-line forward -- no fs2-kafka wiring is duplicated.
 */
trait ConsumerOps {

  /**
   * `zio._` brings its own `Int#seconds` extension into scope, which conflicts with
   * `scala.concurrent.duration`'s; default parameters below use this constant instead of the
   * `5.seconds` sugar to avoid that ambiguity.
   */
  private val DefaultTimeout: FiniteDuration = FiniteDuration(5, SECONDS)

  def consumeFirstStringMessageFrom(
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): Task[String] =
    TestContainersKafka.consumeFirstStringMessageFrom[Task](topic, autoCommit, timeout, consumerProperties)

  def consumeNumberStringMessagesFrom(
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): Task[List[String]] =
    TestContainersKafka.consumeNumberStringMessagesFrom[Task](topic, number, autoCommit, timeout, consumerProperties)

  def consumeFirstMessageFrom[V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[Task, V]): Task[V] =
    TestContainersKafka.consumeFirstMessageFrom[Task, V](topic, autoCommit, timeout, consumerProperties)

  def consumeFirstKeyedMessageFrom[K, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[Task, K],
    valueDeserializer: Deserializer[Task, V]
  ): Task[(K, V)] =
    TestContainersKafka.consumeFirstKeyedMessageFrom[Task, K, V](topic, autoCommit, timeout, consumerProperties)

  def consumeNumberMessagesFrom[V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[Task, V]): Task[List[V]] =
    TestContainersKafka.consumeNumberMessagesFrom[Task, V](topic, number, autoCommit, timeout, consumerProperties)

  def consumeNumberKeyedMessagesFrom[K, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[Task, K],
    valueDeserializer: Deserializer[Task, V]
  ): Task[List[(K, V)]] =
    TestContainersKafka.consumeNumberKeyedMessagesFrom[Task, K, V](
      topic,
      number,
      autoCommit,
      timeout,
      consumerProperties
    )

  def consumeNumberMessagesFromTopics[V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[Task, V]): Task[Map[String, List[V]]] =
    TestContainersKafka.consumeNumberMessagesFromTopics[Task, V](
      topics,
      number,
      autoCommit,
      timeout,
      consumerProperties
    )

  def consumeNumberKeyedMessagesFromTopics[K, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = DefaultTimeout,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[Task, K],
    valueDeserializer: Deserializer[Task, V]
  ): Task[Map[String, List[(K, V)]]] =
    TestContainersKafka.consumeNumberKeyedMessagesFromTopics[Task, K, V](
      topics,
      number,
      autoCommit,
      timeout,
      consumerProperties
    )

  /**
   * The consumer as a scoped resource: its release is registered as a `Scope` finalizer instead of
   * threading an `fs2.Stream`/cats `Resource` through calling code. This replaces ce's
   * callback-style `withConsumer` by design -- `ZIO.scoped { consumer.flatMap(...) }` is the
   * idiomatic ZIO shape for "run this with a resource", so there's no forward of `withConsumer`
   * itself here.
   */
  def consumer[K, V](
    implicit config: C,
    keyDeserializer: Deserializer[Task, K],
    valueDeserializer: Deserializer[Task, V]
  ): RIO[Scope, KafkaConsumer[Task, K, V]] =
    TestContainersKafka.consumerResource[Task, K, V].toScopedZIO
}

object ConsumerOps extends ConsumerOps
