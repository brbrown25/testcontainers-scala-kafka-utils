package com.bbrownsound.kafka.zio.ops

import fs2.kafka.KafkaAdminClient
import zio._
import zio.interop.catz._

import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.types._

/**
 * A ZIO-idiomatic forward of [[com.bbrownsound.kafka.ce.ops.AdminOps]], specialized to ZIO's `Task`.
 * `zio.interop.catz._` supplies the `cats.effect.Async[Task]` instance ce's `F[_]: Async` ops need,
 * so every method here is a one-line forward -- no fs2-kafka wiring is duplicated.
 */
trait AdminOps {

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.createCustomTopics]], lifted into `Task`. */
  def createCustomTopics(
    topics: List[String],
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Task[Unit] =
    TestContainersKafka.createCustomTopics[Task](topics, topicConfig, partitions, replicationFactor)

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.createCustomTopic]], lifted into `Task`. */
  def createCustomTopic(
    topic: String,
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Task[Unit] =
    TestContainersKafka.createCustomTopic[Task](topic, topicConfig, partitions, replicationFactor)

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.deleteTopic]], lifted into `Task`. */
  def deleteTopic(topic: String)(implicit config: C): Task[Unit] =
    TestContainersKafka.deleteTopic[Task](topic)

  /** Forwards to ce's [[com.bbrownsound.kafka.ce.ops.AdminOps.deleteTopics]], lifted into `Task`. */
  def deleteTopics(topics: List[String])(implicit config: C): Task[Unit] =
    TestContainersKafka.deleteTopics[Task](topics)

  /**
   * The admin client as a scoped resource: its release is registered as a `Scope` finalizer instead
   * of threading an `fs2.Stream`/cats `Resource` through calling code. This replaces ce's
   * callback-style `withAdminClient` by design -- `ZIO.scoped { adminClient.flatMap(...) }` is the
   * idiomatic ZIO shape for "run this with a resource", so there's no forward of `withAdminClient`
   * itself here.
   */
  def adminClient(implicit config: C): RIO[Scope, KafkaAdminClient[Task]] =
    TestContainersKafka.adminClientResource[Task].toScopedZIO
}

object AdminOps extends AdminOps
