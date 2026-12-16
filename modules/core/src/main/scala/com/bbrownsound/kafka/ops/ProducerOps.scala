package com.bbrownsound.kafka.ops

import org.apache.kafka.clients.producer.KafkaProducer
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.common.serialization.Serializer

import java.util.Properties

import com.bbrownsound.kafka.types._

/**
 * Synchronous produce ops built directly on the raw Java Kafka client -- no fs2, no cats-effect.
 * The `ce` module's `F[_]: Async` ops are a separate, thicker layer built on top of fs2-kafka;
 * these are the neutral foundation every effect-specific module (`ce`, `zio`, `kyo`) can reach
 * for a plain blocking call without pulling in an unrelated effect system's runtime.
 */
trait ProducerOps {

  /** Produce a String message to a topic with an empty (not null) key. */
  def publishStringMessageToKafka(topic: String, message: String)(implicit config: C): Unit =
    publishToKafka[String, String](topic, "", message)(config, Serdes.stringSerializer, Serdes.stringSerializer)

  /** Produce a keyed message to the given topic. */
  def publishToKafka[K, V](topic: String, key: K, message: V)(
    implicit config: C,
    keySerializer: Serializer[K],
    valueSerializer: Serializer[V]
  ): Unit = publishToKafka(topic, Seq((key, message)))

  /** Produce a single message, as a `ProducerRecord` (String key). */
  def publishToKafka[V](
    producerRecord: ProducerRecord[String, V]
  )(implicit config: C, valueSerializer: Serializer[V]): Unit =
    withProducer[String, V, Unit](Serdes.stringSerializer, valueSerializer) { producer =>
      producer.send(producerRecord).get()
      ()
    }

  /** Produce multiple messages to the given topic. */
  def publishToKafka[K, V](topic: String, messages: Seq[(K, V)])(
    implicit config: C,
    keySerializer: Serializer[K],
    valueSerializer: Serializer[V]
  ): Unit =
    withProducer[K, V, Unit](keySerializer, valueSerializer) { producer =>
      messages.foreach { case (key, value) => producer.send(new ProducerRecord[K, V](topic, key, value)).get() }
    }

  /**
   * A new producer. Unlike `withProducer`, the caller is responsible for calling `.close()` on
   * it themselves -- this is the escape hatch for callers managing the producer's lifetime
   * another way (e.g. threading it through another effect type's own resource abstraction).
   */
  def producer[K, V](
    implicit config: C,
    keySerializer: Serializer[K],
    valueSerializer: Serializer[V]
  ): KafkaProducer[K, V] = {
    val props = new Properties()
    props.put("bootstrap.servers", config.bootstrapServer)
    config.customProducerProperties.foreach { case (k, v) => props.put(k, v) }
    new KafkaProducer[K, V](props, keySerializer, valueSerializer)
  }

  /** Run `body` with a producer, closing it afterwards. */
  def withProducer[K, V, T](body: KafkaProducer[K, V] => T)(
    implicit config: C,
    keySerializer: Serializer[K],
    valueSerializer: Serializer[V]
  ): T = withProducer(keySerializer, valueSerializer)(body)

  private def withProducer[K, V, T](keySerializer: Serializer[K], valueSerializer: Serializer[V])(
    body: KafkaProducer[K, V] => T
  )(implicit config: C): T = {
    val p = producer(config, keySerializer, valueSerializer)
    try body(p)
    finally p.close()
  }
}

object ProducerOps extends ProducerOps
