package com.bbrownsound.kafka.ce.ops

import cats.effect._
import fs2.kafka._
import org.apache.kafka.clients.admin.NewTopic

import scala.jdk.CollectionConverters._

import com.bbrownsound.kafka.ops.ClientProperties
import com.bbrownsound.kafka.ops.{TestContainersKafka => BlockingTestContainersKafka}
import com.bbrownsound.kafka.types._

/** Forwards to `core`'s own synchronous ops -- no cats-effect runtime is involved here at all. */
trait UnsafeAdminOps extends AdminOps {
  def unsafeCreateCustomTopics(
    topics: List[String],
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Unit =
    BlockingTestContainersKafka.createCustomTopics(topics, topicConfig, partitions, replicationFactor)

  def unsafeCreateCustomTopic(
    topic: String,
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Unit =
    BlockingTestContainersKafka.createCustomTopic(topic, topicConfig, partitions, replicationFactor)

  def unsafeDeleteTopic(topic: String)(implicit config: C): Unit =
    BlockingTestContainersKafka.deleteTopic(topic)

  def unsafeDeleteTopics(topics: List[String])(implicit config: C): Unit =
    BlockingTestContainersKafka.deleteTopics(topics)
}

trait AdminOps {
  def createCustomTopics[F[_]: Async](
    topics: List[String],
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): F[Unit] =
    withAdminClient { (adminClient: KafkaAdminClient[F]) =>
      val newTopics = topics.map(new NewTopic(_, partitions, replicationFactor.toShort).configs(topicConfig.asJava))
      adminClient.createTopics(newTopics)
    }

  def createCustomTopic[F[_]: Async](
    topic: String,
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): F[Unit] =
    withAdminClient { (adminClient: KafkaAdminClient[F]) =>
      val newTopic = new NewTopic(topic, partitions, replicationFactor.toShort).configs(topicConfig.asJava)
      adminClient.createTopic(newTopic)
    }

  def deleteTopic[F[_]: Async](topic: String)(implicit config: C): F[Unit] =
    withAdminClient((adminClient: KafkaAdminClient[F]) => adminClient.deleteTopic(topic))

  def deleteTopics[F[_]: Async](topics: List[String])(implicit config: C): F[Unit] =
    withAdminClient((adminClient: KafkaAdminClient[F]) => adminClient.deleteTopics(topics))

  /**
   * The admin client as a `Resource`, for callers that manage the resource's lifetime themselves
   * (e.g. converting it to another effect type's own scope/resource abstraction) instead of a
   * callback.
   */
  def adminClientResource[F[_]: Async](implicit config: C): Resource[F, KafkaAdminClient[F]] =
    KafkaAdminClient
      .stream[F](AdminClientSettings(config.bootstrapServer).withProperties(ClientProperties.admin))
      .compile
      .resource
      .lastOrError

  def withAdminClient[F[_]: Async, T](
    body: KafkaAdminClient[F] => F[T]
  )(implicit config: C): F[T] =
    adminClientResource[F].use(body)
}
