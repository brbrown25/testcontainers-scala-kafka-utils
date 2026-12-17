package com.bbrownsound.kafka.ce.ops

import cats.data.NonEmptyList
import cats.effect._
import cats.implicits._
import fs2.Chunk
import fs2.kafka._
import org.apache.kafka.clients.consumer.{KafkaConsumer => JKafkaConsumer}
import org.apache.kafka.common.serialization.{Deserializer => JDeserializer}

import scala.collection.compat._
import scala.concurrent.duration.DurationInt
import scala.concurrent.duration.FiniteDuration

import com.bbrownsound.kafka.ops.ClientProperties
import com.bbrownsound.kafka.ops.{TestContainersKafka => BlockingTestContainersKafka}
import com.bbrownsound.kafka.types._

/** Forwards to `core`'s own synchronous ops -- no cats-effect runtime is involved here at all. */
trait UnsafeConsumerOps extends ConsumerOps {

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeFirstStringMessageFrom]]; no `F[_]` involved. */
  def unsafeConsumeFirstStringMessageFrom(
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): String =
    BlockingTestContainersKafka.consumeFirstStringMessageFrom(topic, autoCommit, timeout, consumerProperties)

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeNumberStringMessagesFrom]]; no `F[_]` involved. */
  def unsafeConsumeNumberStringMessagesFrom(
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): List[String] =
    BlockingTestContainersKafka.consumeNumberStringMessagesFrom(
      topic,
      number,
      autoCommit,
      timeout,
      consumerProperties
    )

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeFirstMessageFrom]]; no `F[_]` involved. */
  def unsafeConsumeFirstMessageFrom[V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: JDeserializer[V]): V =
    BlockingTestContainersKafka.consumeFirstMessageFrom(topic, autoCommit, timeout, consumerProperties)

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeFirstKeyedMessageFrom]]; no `F[_]` involved. */
  def unsafeConsumeFirstKeyedMessageFrom[K, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: JDeserializer[K],
    valueDeserializer: JDeserializer[V]
  ): (K, V) =
    BlockingTestContainersKafka.consumeFirstKeyedMessageFrom(topic, autoCommit, timeout, consumerProperties)(
      config,
      keyDeserializer,
      valueDeserializer
    )

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeNumberMessagesFrom]]; no `F[_]` involved. */
  def unsafeConsumeNumberMessagesFrom[V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: JDeserializer[V]): List[V] =
    BlockingTestContainersKafka.consumeNumberMessagesFrom(topic, number, autoCommit, timeout, consumerProperties)

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeNumberKeyedMessagesFrom]]; no `F[_]` involved. */
  def unsafeConsumeNumberKeyedMessagesFrom[K, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: JDeserializer[K],
    valueDeserializer: JDeserializer[V]
  ): List[(K, V)] =
    BlockingTestContainersKafka.consumeNumberKeyedMessagesFrom(
      topic,
      number,
      autoCommit,
      timeout,
      consumerProperties
    )(
      config,
      keyDeserializer,
      valueDeserializer
    )

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeNumberMessagesFromTopics]]; no `F[_]` involved. */
  def unsafeConsumeNumberMessagesFromTopics[V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: JDeserializer[V]): Map[String, List[V]] =
    BlockingTestContainersKafka.consumeNumberMessagesFromTopics(
      topics,
      number,
      autoCommit,
      timeout,
      consumerProperties
    )

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ConsumerOps.consumeNumberKeyedMessagesFromTopics]]; no `F[_]` involved. */
  def unsafeConsumeNumberKeyedMessagesFromTopics[K, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: JDeserializer[K],
    valueDeserializer: JDeserializer[V]
  ): Map[String, List[(K, V)]] =
    BlockingTestContainersKafka.consumeNumberKeyedMessagesFromTopics(
      topics,
      number,
      autoCommit,
      timeout,
      consumerProperties
    )(
      config,
      keyDeserializer,
      valueDeserializer
    )

  /**
   * A new consumer, blocking on `.close()` itself when `body` returns. Unlike the `F[_]`-based
   * `withConsumer`, this runs and closes synchronously outside any effect system; see
   * [[com.bbrownsound.kafka.ops.ConsumerOps.withConsumer]].
   */
  def unsafeWithConsumer[K, V, T](body: JKafkaConsumer[K, V] => T)(
    implicit config: C,
    keyDeserializer: JDeserializer[K],
    valueDeserializer: JDeserializer[V]
  ): T = BlockingTestContainersKafka.withConsumer(body)(config, keyDeserializer, valueDeserializer)
}

trait ConsumerOps {

  /** Consume the first String message on `topic`, as an `F[_]` effect that completes once it arrives or `timeout` elapses. */
  def consumeFirstStringMessageFrom[F[_]: Async](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): F[String] =
    consumeNumberStringMessagesFrom[F](topic, 1, autoCommit, timeout, consumerProperties).map(_.head)

  /** Consume the first `number` String messages on `topic`; see `consumeFirstStringMessageFrom`. */
  def consumeNumberStringMessagesFrom[F[_]: Async](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): F[List[String]] =
    consumeNumberMessagesFrom[F, String](topic, number, autoCommit, timeout, consumerProperties)

  /** Consume the first message of value type `V` on `topic`, as an `F[_]` effect that completes once it arrives or `timeout` elapses. */
  def consumeFirstMessageFrom[F[_]: Async, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    valueDeserializer: Deserializer[F, V]
  ): F[V] =
    consumeNumberMessagesFrom[F, V](topic, 1, autoCommit, timeout, consumerProperties).map(_.head)

  /** Consume the first key/value-typed (`K`/`V`) message on `topic`; see `consumeFirstMessageFrom`. */
  def consumeFirstKeyedMessageFrom[F[_]: Async, K, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[(K, V)] =
    consumeNumberKeyedMessagesFrom[F, K, V](topic, 1, autoCommit, timeout, consumerProperties).map(_.head)

  /** Consume the first `number` messages of value type `V` on `topic`, as an `F[_]` effect that completes once they arrive or `timeout` elapses. */
  def consumeNumberMessagesFrom[F[_]: Async, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    valueDeserializer: Deserializer[F, V]
  ): F[List[V]] =
    consumeNumberMessagesFromTopics[F, V](Set(topic), number, autoCommit, timeout, consumerProperties).map(
      _.values.toList.flatten
    )

  /** Consume the first `number` key/value-typed (`K`/`V`) messages on `topic`; see `consumeNumberMessagesFrom`. */
  def consumeNumberKeyedMessagesFrom[F[_]: Async, K, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[List[(K, V)]] =
    consumeNumberKeyedMessagesFromTopics[F, K, V](
      Set(topic),
      number,
      autoCommit,
      timeout,
      consumerProperties
    ).map(_.values.toList.flatten)

  /** Consume the first `number` messages of value type `V` across multiple `topics`, grouped by topic in the result. */
  def consumeNumberMessagesFromTopics[F[_]: Async, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    valueDeserializer: Deserializer[F, V]
  ): F[Map[String, List[V]]] =
    consumeNumberKeyedMessagesFromTopics[F, Unit, V](
      topics,
      number,
      autoCommit,
      timeout,
      consumerProperties
    ).map(
      _.view
        .mapValues(_.map { case (_, m) => m })
        .toMap
    )

  /**
   * Consume the first `number` key/value-typed (`K`/`V`) messages across multiple `topics`,
   * streaming from a single subscribed consumer until either `number` messages (across all
   * topics combined) have arrived or `timeout` elapses, then grouping the results by topic.
   */
  def consumeNumberKeyedMessagesFromTopics[F[_]: Async, K, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[Map[String, List[(K, V)]]] =
    // fs2-kafka defaults `auto.offset.reset` to `none` and sets no `group.id`, so a consumer
    // reading a topic no one has ever subscribed to with this group would throw rather than
    // read from the start. Each call here is a one-shot read of what's already on the topic
    // (mirroring embedded-kafka), so start from `ClientProperties.consumer`'s defaults (a fresh
    // group id, `earliest`), which both custom property maps can override. `subscribe` needs a
    // provably non-empty collection of topics (`Reducible[G]`), which no cats instance provides for a plain `Set`;
    // match on the conversion (deferring an empty-topics failure into `F`) instead of threading
    // an unsatisfiable `Reducible[Set]` through the API.
    NonEmptyList.fromList(topics.toList) match {
      case None =>
        Async[F].raiseError(new IllegalArgumentException("topics must not be empty"))
      case Some(topicsNel) =>
        val settings = ConsumerSettings(
          keyDeserializer = keyDeserializer,
          valueDeserializer = valueDeserializer
        ).withBootstrapServers(config.bootstrapServer)
          .withProperties(ClientProperties.consumer(autoCommit, consumerProperties))
        KafkaConsumer
          .stream(settings)
          // Not `.subscribe(topicsNel).records` (fs2-kafka's StreamOps extension): fs2-core
          // 3.16.0 added its own `Stream.subscribe(Flow.Subscriber[A])` member method, which
          // wins over the extension since Scala always prefers a type's own member over an
          // extension method of the same name, regardless of whether the argument types match.
          // Calling `subscribe` on the `KafkaConsumer` value itself (not the `Stream`) sidesteps
          // the collision entirely.
          .evalTap(_.subscribe(topicsNel))
          .flatMap(_.records)
          .interruptAfter(timeout)
          .take(number)
          .map { committable =>
            (
              Map(
                committable.record.topic -> List((committable.record.key, committable.record.value))
              ),
              committable.offset
            )
          }
          .through(handleCommit(autoCommit, _))
          .unchunks
          .compile
          .foldMonoid
    }

  private def handleCommit[F[_]: Async, V, K](
    autoCommit: Boolean,
    c: fs2.Stream[F, (Map[String, List[(K, V)]], CommittableOffset[F])]
  ): fs2.Stream[F, Chunk[Map[String, List[(K, V)]]]] =
    if (autoCommit) {
      // Commit each record's offset inline, as part of the same evalMap `take(number)` is already
      // letting through, rather than deferring to `groupWithin`'s buffer: batching the commit lets
      // `take` stop pulling from the consumer before a still-pending async commit gets the poll
      // cycle it needs to flush, which hangs until `commitTimeout`.
      c.evalMap { case (data, offset) => offset.commit.as(Chunk(data)) }
    } else {
      c.map(r => Chunk(r._1))
    }

  /**
   * The consumer as a `Resource`, for callers that manage the resource's lifetime themselves
   * (e.g. converting it to another effect type's own scope/resource abstraction) instead of a
   * callback. It starts from the same defaults as the `consume*` helpers (a fresh `group.id`,
   * `earliest`, no auto-commit), layered as described on `ClientProperties.consumer`.
   */
  def consumerResource[F[_]: Async, K, V](
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): Resource[F, KafkaConsumer[F, K, V]] = {
    val settings = ConsumerSettings(
      keyDeserializer = keyDeserializer,
      valueDeserializer = valueDeserializer
    ).withBootstrapServers(config.bootstrapServer).withProperties(ClientProperties.consumer(autoCommit = false))
    KafkaConsumer.stream(settings).compile.resource.lastOrError
  }

  /** Run `body` with a consumer, releasing it afterwards regardless of success or failure. */
  def withConsumer[F[_]: Async, K, V, T](body: KafkaConsumer[F, K, V] => F[T])(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[T] = consumerResource[F, K, V].use(body)
}
