package com.bbrownsound.kafka.kyo.ops

import cats.effect.IO
import fs2.kafka.KafkaProducer
import fs2.kafka.ProducerRecord
import fs2.kafka.Serializer
import kyo._

import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.types._

/**
 * A direct-style forward of [[com.bbrownsound.kafka.ce.ops.ProducerOps]]: every method calls ce's
 * `F[_]: Async` ops instantiated at `cats.effect.IO`, then lifts the resulting `IO[A]` into Kyo's
 * effect row with `kyo-cats`'s `Cats.get` -- no fs2-kafka wiring is duplicated.
 */
trait ProducerOps {

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishStringMessageToKafka]], lifted into Kyo's effect row via `IO`. */
  def publishStringMessageToKafka(topic: String, message: String)(
    implicit config: C
  ): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.publishStringMessageToKafka[IO](topic, message))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishToKafka]], lifted into Kyo's effect row via `IO`. */
  def publishToKafka[K, V](topic: String, key: K, message: V)(
    implicit config: C,
    keySerializer: Serializer[IO, K],
    serializer: Serializer[IO, V]
  ): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.publishToKafka[IO, K, V](topic, key, message))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishToKafka]], lifted into Kyo's effect row via `IO`. */
  def publishToKafka[V](
    producerRecord: ProducerRecord[String, V]
  )(implicit config: C, serializer: Serializer[IO, V]): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.publishToKafka[IO, V](producerRecord))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.ProducerOps.publishToKafka]], lifted into Kyo's effect row via `IO`. */
  def publishToKafka[K, V](topic: String, messages: Seq[(K, V)])(
    implicit config: C,
    keySerializer: Serializer[IO, K],
    serializer: Serializer[IO, V]
  ): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.publishToKafka[IO, K, V](topic, messages))

  /**
   * Run `body` with the producer; the Kyo->IO run boundary is crossed only here, at the edge of
   * this call, same as ce's `Unsafe*` trait crosses to `IO` only once per call.
   */
  def withProducer[K, V, T](body: KafkaProducer.Metrics[IO, K, V] => T < (Abort[Throwable] & Async))(
    implicit config: C,
    keySerializer: Serializer[IO, K],
    valueSerializer: Serializer[IO, V]
  ): T < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.withProducer[IO, K, V, T](producer => Cats.run(body(producer))))
}

object ProducerOps extends ProducerOps
