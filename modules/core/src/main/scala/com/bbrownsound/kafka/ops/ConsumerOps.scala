package com.bbrownsound.kafka.ops

import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.Deserializer

import scala.collection.compat._
import scala.collection.mutable.ArrayBuffer
import scala.concurrent.duration.DurationInt
import scala.concurrent.duration.FiniteDuration
import scala.jdk.CollectionConverters._

import java.time.Duration
import java.util.Properties

import com.bbrownsound.kafka.types._

/**
 * Synchronous consume ops built directly on the raw Java Kafka client -- no fs2, no cats-effect.
 * See [[ProducerOps]] for why this exists alongside the `ce` module's `F[_]: Async` ops.
 */
trait ConsumerOps {

  /** Consume the first String message on `topic`, blocking until it arrives or `timeout` elapses. */
  def consumeFirstStringMessageFrom(
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): String =
    consumeNumberStringMessagesFrom(topic, 1, autoCommit, timeout, consumerProperties).head

  /** Consume the first `number` String messages on `topic`; see `consumeFirstStringMessageFrom`. */
  def consumeNumberStringMessagesFrom(
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C): List[String] =
    consumeNumberMessagesFrom[String](topic, number, autoCommit, timeout, consumerProperties)(
      config,
      Serdes.stringDeserializer
    )

  /** Consume the first message of value type `V` on `topic`, blocking until it arrives or `timeout` elapses. */
  def consumeFirstMessageFrom[V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[V]): V =
    consumeNumberMessagesFrom[V](topic, 1, autoCommit, timeout, consumerProperties).head

  /** Consume the first key/value-typed (`K`/`V`) message on `topic`; see `consumeFirstMessageFrom`. */
  def consumeFirstKeyedMessageFrom[K, V](
    topic: String,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, keyDeserializer: Deserializer[K], valueDeserializer: Deserializer[V]): (K, V) =
    consumeNumberKeyedMessagesFrom[K, V](topic, 1, autoCommit, timeout, consumerProperties).head

  /** Consume the first `number` messages of value type `V` on `topic`, blocking until they arrive or `timeout` elapses. */
  def consumeNumberMessagesFrom[V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[V]): List[V] =
    consumeNumberMessagesFromTopics[V](Set(topic), number, autoCommit, timeout, consumerProperties)
      .getOrElse(topic, Nil)

  /** Consume the first `number` key/value-typed (`K`/`V`) messages on `topic`; see `consumeNumberMessagesFrom`. */
  def consumeNumberKeyedMessagesFrom[K, V](
    topic: String,
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, keyDeserializer: Deserializer[K], valueDeserializer: Deserializer[V]): List[(K, V)] =
    consumeNumberKeyedMessagesFromTopics[K, V](Set(topic), number, autoCommit, timeout, consumerProperties)
      .getOrElse(topic, Nil)

  /** Consume the first `number` messages of value type `V` across multiple `topics`, grouped by topic in the result. */
  def consumeNumberMessagesFromTopics[V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(implicit config: C, valueDeserializer: Deserializer[V]): Map[String, List[V]] =
    consumeNumberKeyedMessagesFromTopics[String, V](topics, number, autoCommit, timeout, consumerProperties)(
      config,
      Serdes.stringDeserializer,
      valueDeserializer
    ).view.mapValues(_.map { case (_, v) => v }).toMap

  /**
   * Consume the first `number` key/value-typed (`K`/`V`) messages across multiple `topics`,
   * polling a single subscribed consumer until either `number` messages (across all topics
   * combined) have arrived or `timeout` elapses, then grouping the results by topic.
   */
  def consumeNumberKeyedMessagesFromTopics[K, V](
    topics: Set[String],
    number: Int,
    autoCommit: Boolean = false,
    timeout: FiniteDuration = 5.seconds,
    consumerProperties: Map[String, String] = Map.empty
  )(
    implicit config: C,
    keyDeserializer: Deserializer[K],
    valueDeserializer: Deserializer[V]
  ): Map[String, List[(K, V)]] = {
    require(topics.nonEmpty, "topics must not be empty")
    withConsumer[K, V, Map[String, List[(K, V)]]](
      keyDeserializer,
      valueDeserializer,
      autoCommit,
      consumerProperties
    ) { consumer =>
      consumer.subscribe(topics.asJava)
      val collected = ArrayBuffer.empty[(String, K, V)]
      val deadline  = System.nanoTime() + timeout.toNanos
      while (collected.size < number && System.nanoTime() < deadline) {
        val remaining = Duration.ofNanos(math.max(0L, deadline - System.nanoTime()))
        val records   = consumer.poll(remaining)
        records.asScala.foreach { record =>
          if (collected.size < number) collected += ((record.topic(), record.key(), record.value()))
        }
        if (autoCommit) consumer.commitSync()
      }
      collected.toList.groupBy(_._1).view.mapValues(_.map { case (_, k, v) => (k, v) }).toMap
    }
  }

  /**
   * A new consumer, already subscribed to nothing. Unlike `withConsumer`, the caller is
   * responsible for calling `.close()` on it themselves. Properties are layered as described on
   * [[ClientProperties.consumer]].
   */
  def consumer[K, V](autoCommit: Boolean = false, consumerProperties: Map[String, String] = Map.empty)(
    implicit config: C,
    keyDeserializer: Deserializer[K],
    valueDeserializer: Deserializer[V]
  ): KafkaConsumer[K, V] = {
    val props = new Properties()
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, config.bootstrapServer)
    ClientProperties.consumer(autoCommit, consumerProperties).foreach { case (k, v) => props.put(k, v) }
    new KafkaConsumer[K, V](props, keyDeserializer, valueDeserializer)
  }

  /** Run `body` with a consumer, closing it afterwards. */
  def withConsumer[K, V, T](body: KafkaConsumer[K, V] => T)(
    implicit config: C,
    keyDeserializer: Deserializer[K],
    valueDeserializer: Deserializer[V]
  ): T = withConsumer(keyDeserializer, valueDeserializer, autoCommit = false, consumerProperties = Map.empty)(body)

  private def withConsumer[K, V, T](
    keyDeserializer: Deserializer[K],
    valueDeserializer: Deserializer[V],
    autoCommit: Boolean,
    consumerProperties: Map[String, String]
  )(
    body: KafkaConsumer[K, V] => T
  )(implicit config: C): T = {
    val c = consumer[K, V](autoCommit, consumerProperties)(config, keyDeserializer, valueDeserializer)
    try body(c)
    finally c.close()
  }
}

object ConsumerOps extends ConsumerOps
