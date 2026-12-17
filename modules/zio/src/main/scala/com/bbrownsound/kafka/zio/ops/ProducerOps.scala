package com.bbrownsound.kafka.zio.ops

import fs2.kafka.ProducerRecord
import fs2.kafka.Serializer
import zio._
import zio.interop.catz._

import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.types._

/**
 * A ZIO-idiomatic forward of [[com.bbrownsound.kafka.ce.ops.ProducerOps]], specialized to ZIO's `Task`.
 * `zio.interop.catz._` supplies the `cats.effect.Async[Task]` instance ce's `F[_]: Async` ops need,
 * so every method here is a one-line forward -- no fs2-kafka wiring is duplicated.
 */
trait ProducerOps {

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishStringMessageToKafka]], lifted into `Task`. */
  def publishStringMessageToKafka(topic: String, message: String)(implicit config: C): Task[Unit] =
    TestContainersKafka.publishStringMessageToKafka[Task](topic, message)

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishToKafka]], lifted into `Task`. */
  def publishToKafka[K, V](topic: String, key: K, message: V)(
    implicit config: C,
    keySerializer: Serializer[Task, K],
    serializer: Serializer[Task, V]
  ): Task[Unit] = TestContainersKafka.publishToKafka[Task, K, V](topic, key, message)

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishToKafka]], lifted into `Task`. */
  def publishToKafka[V](
    producerRecord: ProducerRecord[String, V]
  )(implicit config: C, serializer: Serializer[Task, V]): Task[Unit] =
    TestContainersKafka.publishToKafka[Task, V](producerRecord)

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishToKafka]], lifted into `Task`. */
  def publishToKafka[K, V](topic: String, messages: Seq[(K, V)])(
    implicit config: C,
    keySerializer: Serializer[Task, K],
    serializer: Serializer[Task, V]
  ): Task[Unit] = TestContainersKafka.publishToKafka[Task, K, V](topic, messages)

  /**
   * The producer as a scoped resource: its release is registered as a `Scope` finalizer instead of
   * threading an `fs2.Stream`/cats `Resource` through calling code. This replaces ce's
   * callback-style `withProducer` by design -- `ZIO.scoped { producer.flatMap(...) }` is the
   * idiomatic ZIO shape for "run this with a resource", so there's no forward of `withProducer`
   * itself here.
   */
  def producer[K, V](
    implicit config: C,
    keySerializer: Serializer[Task, K],
    valueSerializer: Serializer[Task, V]
  ): RIO[Scope, fs2.kafka.KafkaProducer.Metrics[Task, K, V]] =
    TestContainersKafka.producerResource[Task, K, V].toScopedZIO
}

object ProducerOps extends ProducerOps
