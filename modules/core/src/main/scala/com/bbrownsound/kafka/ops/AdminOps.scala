package com.bbrownsound.kafka.ops

import org.apache.kafka.clients.admin.Admin
import org.apache.kafka.clients.admin.AdminClientConfig
import org.apache.kafka.clients.admin.NewTopic

import scala.jdk.CollectionConverters._

import java.util.Properties

import com.bbrownsound.kafka.types._

/**
 * Synchronous topic-admin ops built directly on the raw Java Kafka client -- no fs2, no
 * cats-effect. See [[ProducerOps]] for why this exists alongside the `ce` module's `F[_]: Async`
 * ops.
 */
trait AdminOps {

  /** Create multiple topics, blocking until the broker confirms they exist. */
  def createCustomTopics(
    topics: List[String],
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Unit =
    withAdminClient { adminClient =>
      val newTopics = topics.map(new NewTopic(_, partitions, replicationFactor.toShort).configs(topicConfig.asJava))
      adminClient.createTopics(newTopics.asJava).all().get()
      ()
    }

  /** Create a single topic; see `createCustomTopics`. */
  def createCustomTopic(
    topic: String,
    topicConfig: Map[String, String] = Map.empty,
    partitions: Int = 1,
    replicationFactor: Int = 1
  )(implicit config: C): Unit = createCustomTopics(List(topic), topicConfig, partitions, replicationFactor)

  /** Delete a single topic; see `deleteTopics`. */
  def deleteTopic(topic: String)(implicit config: C): Unit = deleteTopics(List(topic))

  /** Delete multiple topics, blocking until the broker confirms they're gone. */
  def deleteTopics(topics: List[String])(implicit config: C): Unit =
    withAdminClient { adminClient =>
      adminClient.deleteTopics(topics.asJava).all().get()
      ()
    }

  /**
   * A new admin client. Unlike `withAdminClient`, the caller is responsible for calling
   * `.close()` on it themselves.
   */
  def adminClient(implicit config: C): Admin = {
    val props = new Properties()
    props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, config.bootstrapServer)
    ClientProperties.admin.foreach { case (k, v) => props.put(k, v) }
    Admin.create(props)
  }

  /** Run `body` with an admin client, closing it afterwards. */
  def withAdminClient[T](body: Admin => T)(implicit config: C): T = {
    val client = adminClient
    try body(client)
    finally client.close()
  }
}

object AdminOps extends AdminOps
