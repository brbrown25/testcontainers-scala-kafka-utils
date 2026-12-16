package com.bbrownsound.kafka.ops

import cats.data.NonEmptyList
import cats.effect._
import cats.implicits._
import fs2.Chunk
import fs2.kafka._
import org.apache.kafka.clients.consumer.ConsumerConfig

import scala.collection.compat._
import scala.concurrent.duration.DurationInt
import scala.concurrent.duration.FiniteDuration

import java.util.UUID

import com.bbrownsound.kafka.types._

trait UnsafeConsumerOps extends ConsumerOps {
  def unsafeConsumeFirstStringMessageFrom(
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(implicit config: C, runtime: unsafe.IORuntime): String =
    consumeNumberStringMessagesFrom[IO](topic, 1, autoCommit, timeout).map(_.head).unsafeRunSync()

  def unsafeConsumeNumberStringMessagesFrom(
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(implicit config: C, runtime: unsafe.IORuntime): List[String] =
    consumeNumberMessagesFrom[IO, String](topic, number, autoCommit, timeout).unsafeRunSync()

  def unsafeConsumeFirstMessageFrom[V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    valueDeserializer: Deserializer[IO, V],
    runtime: unsafe.IORuntime
  ): V =
    consumeNumberMessagesFrom[IO, V](topic, 1, autoCommit, timeout).map(_.head).unsafeRunSync()

  def unsafeConsumeFirstKeyedMessageFrom[K, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V],
    runtime: unsafe.IORuntime
  ): (K, V) = consumeNumberKeyedMessagesFrom[IO, K, V](topic, 1, autoCommit, timeout).map(_.head).unsafeRunSync()

  def unsafeConsumeNumberMessagesFrom[V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    valueDeserializer: Deserializer[IO, V],
    runtime: unsafe.IORuntime
  ): List[V] =
    consumeNumberMessagesFromTopics[IO, V](Set(topic), number, autoCommit, timeout)
      .map(_.values.toList.flatten)
      .unsafeRunSync()

  def unsafeConsumeNumberKeyedMessagesFrom[K, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V],
    runtime: unsafe.IORuntime
  ): List[(K, V)] =
    consumeNumberKeyedMessagesFromTopics[IO, K, V](
      Set(topic),
      number,
      autoCommit,
      timeout
    ).map(_.values.toList.flatten).unsafeRunSync()

  def unsafeConsumeNumberMessagesFromTopics[V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    valueDeserializer: Deserializer[IO, V],
    runtime: unsafe.IORuntime
  ): Map[String, List[V]] =
    consumeNumberKeyedMessagesFromTopics[IO, String, V](
      topics,
      number,
      autoCommit,
      timeout
    ).map(
      _.view
        .mapValues(_.map { case (_, m) => m })
        .toMap
    ).unsafeRunSync()

  def unsafeConsumeNumberKeyedMessagesFromTopics[K, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V],
    runtime: unsafe.IORuntime
  ): Map[String, List[(K, V)]] =
    consumeNumberKeyedMessagesFromTopics[IO, K, V](topics, number, autoCommit, timeout).unsafeRunSync()

  def unsafeWithConsumer[K, V, T](body: KafkaConsumer[IO, K, V] => T)(
    implicit config: C,
    keyDeserializer: Deserializer[IO, K],
    valueDeserializer: Deserializer[IO, V],
    runtime: unsafe.IORuntime
  ): T = withConsumer[IO, K, V, T](consumer => IO(body(consumer))).unsafeRunSync()
}

trait ConsumerOps {
  def consumeFirstStringMessageFrom[F[_]: Async](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(implicit config: C): F[String] =
    consumeNumberStringMessagesFrom[F](topic, 1, autoCommit, timeout).map(_.head)

  def consumeNumberStringMessagesFrom[F[_]: Async](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(implicit config: C): F[List[String]] =
    consumeNumberMessagesFrom[F, String](topic, number, autoCommit, timeout)

  def consumeFirstMessageFrom[F[_]: Async, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    valueDeserializer: Deserializer[F, V]
  ): F[V] =
    consumeNumberMessagesFrom[F, V](topic, 1, autoCommit, timeout).map(_.head)

  def consumeFirstKeyedMessageFrom[F[_]: Async, K, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[(K, V)] = consumeNumberKeyedMessagesFrom[F, K, V](topic, 1, autoCommit, timeout).map(_.head)

  def consumeNumberMessagesFrom[F[_]: Async, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    valueDeserializer: Deserializer[F, V]
  ): F[List[V]] =
    consumeNumberMessagesFromTopics[F, V](Set(topic), number, autoCommit, timeout).map(_.values.toList.flatten)

  def consumeNumberKeyedMessagesFrom[F[_]: Async, K, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[List[(K, V)]] =
    consumeNumberKeyedMessagesFromTopics[F, K, V](
      Set(topic),
      number,
      autoCommit,
      timeout
    ).map(_.values.toList.flatten)

  def consumeNumberMessagesFromTopics[F[_]: Async, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    valueDeserializer: Deserializer[F, V]
  ): F[Map[String, List[V]]] =
    consumeNumberKeyedMessagesFromTopics[F, Unit, V](
      topics,
      number,
      autoCommit,
      timeout
    ).map(
      _.view
        .mapValues(_.map { case (_, m) => m })
        .toMap
    )

  def consumeNumberKeyedMessagesFromTopics[F[_]: Async, K, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds
  )(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[Map[String, List[(K, V)]]] =
    // fs2-kafka defaults `auto.offset.reset` to `none` and sets no `group.id`, so a consumer
    // reading a topic no one has ever subscribed to with this group would throw rather than
    // read from the start. Each call here is a one-shot read of what's already on the topic
    // (mirroring embedded-kafka), so default to a fresh group id and `earliest`; both can still
    // be overridden via `customConsumerProperties`. `subscribe` needs a provably non-empty
    // collection of topics (`Reducible[G]`), which no cats instance provides for a plain `Set`;
    // match on the conversion (deferring an empty-topics failure into `F`) instead of threading
    // an unsatisfiable `Reducible[Set]` through the API.
    NonEmptyList.fromList(topics.toList) match {
      case None =>
        Async[F].raiseError(new IllegalArgumentException("topics must not be empty"))
      case Some(topicsNel) =>
        val defaultConsumerProperties = Map[String, String](
          ConsumerConfig.GROUP_ID_CONFIG          -> s"testcontainers-scala-kafka-utils-${UUID.randomUUID()}",
          ConsumerConfig.AUTO_OFFSET_RESET_CONFIG -> "earliest"
        )
        val consumerProperties = defaultConsumerProperties ++ config.customConsumerProperties ++ Map[String, String](
          ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG -> autoCommit.toString
        )
        val settings = ConsumerSettings(
          keyDeserializer = keyDeserializer,
          valueDeserializer = valueDeserializer
        ).withBootstrapServers(config.bootstrapServer).withProperties(consumerProperties)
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
   * callback.
   */
  def consumerResource[F[_]: Async, K, V](
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): Resource[F, KafkaConsumer[F, K, V]] = {
    val settings = ConsumerSettings(
      keyDeserializer = keyDeserializer,
      valueDeserializer = valueDeserializer
    ).withBootstrapServers(config.bootstrapServer).withProperties(config.customConsumerProperties)
    KafkaConsumer.stream(settings).compile.resource.lastOrError
  }

  def withConsumer[F[_]: Async, K, V, T](body: KafkaConsumer[F, K, V] => F[T])(
    implicit config: C,
    keyDeserializer: Deserializer[F, K],
    valueDeserializer: Deserializer[F, V]
  ): F[T] = consumerResource[F, K, V].use(body)
}
