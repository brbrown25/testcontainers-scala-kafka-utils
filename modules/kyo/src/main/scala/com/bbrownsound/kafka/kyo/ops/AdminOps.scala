package com.bbrownsound.kafka.kyo.ops

import cats.effect.IO
import fs2.kafka.KafkaAdminClient
import kyo._

import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.types._

/**
 * A direct-style forward of [[com.bbrownsound.kafka.ce.ops.AdminOps]]: every method calls ce's
 * `F[_]: Async` ops instantiated at `cats.effect.IO`, then lifts the resulting `IO[A]` into Kyo's
 * effect row with `kyo-cats`'s `Cats.get` -- no fs2-kafka wiring is duplicated.
 */
trait AdminOps {

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.createCustomTopics]], lifted into Kyo's effect row via `IO`. */
  def createCustomTopics(
    topics: List[String],
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.createCustomTopics[IO](topics, topicConfig, partitions, replicationFactor))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.createCustomTopic]], lifted into Kyo's effect row via `IO`. */
  def createCustomTopic(
    topic: String,
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.createCustomTopic[IO](topic, topicConfig, partitions, replicationFactor))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.deleteTopic]], lifted into Kyo's effect row via `IO`. */
  def deleteTopic(topic: String)(implicit config: C): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.deleteTopic[IO](topic))

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.deleteTopics]], lifted into Kyo's effect row via `IO`. */
  def deleteTopics(topics: List[String])(implicit config: C): Unit < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.deleteTopics[IO](topics))

  /**
   * Run `body` with the admin client; the Kyo->IO run boundary is crossed only here, at the edge
   * of this call, same as ce's `Unsafe*` trait crosses to `IO` only once per call.
   */
  def withAdminClient[T](body: KafkaAdminClient[IO] => T < (Abort[Throwable] & Async))(
    implicit config: C
  ): T < (Abort[Throwable] & Async) =
    Cats.get(TestContainersKafka.withAdminClient[IO, T](adminClient => Cats.run(body(adminClient))))
}

object AdminOps extends AdminOps
