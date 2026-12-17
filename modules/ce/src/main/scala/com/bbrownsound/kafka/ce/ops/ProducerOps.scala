package com.bbrownsound.kafka.ce.ops

import cats.effect._
import cats.implicits._
import fs2.kafka.KafkaProducer
import fs2.kafka.ProducerRecord
import fs2.kafka.ProducerRecords
import fs2.kafka.ProducerSettings
import fs2.kafka.Serializer
import org.apache.kafka.clients.producer.{KafkaProducer => JKafkaProducer}
import org.apache.kafka.common.serialization.{Serializer => JSerializer}

import com.bbrownsound.kafka.ops.{TestContainersKafka => BlockingTestContainersKafka}
import com.bbrownsound.kafka.types._

/** Forwards to `core`'s own synchronous ops -- no cats-effect runtime is involved here at all. */
trait UnsafeProducerOps extends ProducerOps {

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ProducerOps.publishStringMessageToKafka]]; no `F[_]` involved. */
  def unsafePublishStringMessageToKafka(topic: String, message: String)(implicit config: C): Unit =
    BlockingTestContainersKafka.publishStringMessageToKafka(topic, message)

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ProducerOps.publishToKafka]]; no `F[_]` involved. */
  def unsafePublishToKafka[K, V](topic: String, key: K, message: V)(
    implicit config: C,
    keySerializer: JSerializer[K],
    serializer: JSerializer[V]
  ): Unit = BlockingTestContainersKafka.publishToKafka(topic, key, message)

  /** Blocking forward to [[com.bbrownsound.kafka.ops.ProducerOps.publishToKafka]]; no `F[_]` involved. */
  def unsafePublishToKafka[K, V](topic: String, messages: Seq[(K, V)])(
    implicit config: C,
    keySerializer: JSerializer[K],
    serializer: JSerializer[V]
  ): Unit = BlockingTestContainersKafka.publishToKafka(topic, messages)

  /**
   * A new producer, blocking on `.close()` itself when `body` returns. Unlike the `F[_]`-based
   * `withProducer`, this runs and closes synchronously outside any effect system; see
   * [[com.bbrownsound.kafka.ops.ProducerOps.withProducer]].
   */
  def unsafeWithProducer[K, V, T](body: JKafkaProducer[K, V] => T)(
    implicit config: C,
    keySerializer: JSerializer[K],
    valueSerializer: JSerializer[V]
  ): T = BlockingTestContainersKafka.withProducer(body)
}

trait ProducerOps {

  /** Produce a String message to a topic with an empty (not null) key. */
  def publishStringMessageToKafka[F[_]: Async](topic: String, message: String)(implicit config: C): F[Unit] =
    publishToKafka[F, String, String](topic, "", message)

  /** Produce a keyed message (`K`/`V`) to the given topic. */
  def publishToKafka[F[_]: Async, K, V](topic: String, key: K, message: V)(
    implicit config: C,
    keySerializer: Serializer[F, K],
    serializer: Serializer[F, V]
  ): F[Unit] =
    publishToKafka(topic, Seq((key, message)))

  /** Produce a single message, as a `ProducerRecord` (String key). */
  def publishToKafka[F[_]: Async, V](
    producerRecord: ProducerRecord[String, V]
  )(implicit config: C, serializer: Serializer[F, V]): F[Unit] = {
    val settings: ProducerSettings[F, String, V] = ProducerSettings(
      keySerializer = Serializer[F, String],
      valueSerializer = Serializer[F, V]
    ).withBootstrapServers(config.bootstrapServer).withProperties(config.customProducerProperties)
    publishToKafka(
      KafkaProducer.stream(settings),
      ProducerRecords.one(producerRecord)
    )
  }

  /** Produce multiple messages to the given topic. */
  def publishToKafka[F[_]: Async, K, V](topic: String, messages: Seq[(K, V)])(
    implicit config: C,
    keySerializer: Serializer[F, K],
    serializer: Serializer[F, V]
  ): F[Unit] = {
    val settings: ProducerSettings[F, K, V] = ProducerSettings(
      keySerializer = Serializer[F, K],
      valueSerializer = Serializer[F, V]
    ).withBootstrapServers(config.bootstrapServer).withProperties(config.customProducerProperties)
    val records: Seq[ProducerRecord[K, V]] = messages.map { msg =>
      val (k, v) = msg
      ProducerRecord(topic, k, v)
    }
    publishToKafka(
      KafkaProducer.stream(settings),
      ProducerRecords(records.toList)
    )
  }

  /**
   * The producer as a `Resource`, for callers that manage the resource's lifetime themselves
   * (e.g. converting it to another effect type's own scope/resource abstraction) instead of a
   * callback.
   */
  def producerResource[F[_]: Async, K, V](
    implicit config: C,
    keySerializer: Serializer[F, K],
    valueSerializer: Serializer[F, V]
  ): Resource[F, KafkaProducer.Metrics[F, K, V]] = {
    val settings = ProducerSettings(
      keySerializer = keySerializer,
      valueSerializer = valueSerializer
    ).withBootstrapServers(config.bootstrapServer).withProperties(config.customProducerProperties)
    KafkaProducer.stream(settings).compile.resource.lastOrError
  }

  /** Run `body` with a producer, releasing it afterwards regardless of success or failure. */
  def withProducer[F[_]: Async, K, V, T](body: KafkaProducer.Metrics[F, K, V] => F[T])(
    implicit config: C,
    keySerializer: Serializer[F, K],
    valueSerializer: Serializer[F, V]
  ): F[T] = producerResource[F, K, V].use(body)

  /**
   * Publish the provided records to a topic
   * @param kafkaProducer
   * @param records
   * @tparam F
   * @tparam K
   * @tparam V
   * @return
   */
  private def publishToKafka[F[_]: Async, K, V](
    kafkaProducer: fs2.Stream[F, KafkaProducer.Metrics[F, K, V]],
    records: ProducerRecords[K, V]
  ): F[Unit] =
    kafkaProducer
      .evalMap(producer => producer.produce(records).flatten)
      .compile
      .drain
}
