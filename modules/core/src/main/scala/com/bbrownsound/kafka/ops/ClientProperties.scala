package com.bbrownsound.kafka.ops

import org.apache.kafka.clients.consumer.ConsumerConfig

import java.util.UUID

import com.bbrownsound.kafka.types._

/**
 * The client properties every module builds its Kafka clients from, so `core`'s raw clients and
 * `ce`'s fs2-kafka clients can't drift apart. Each map is layered lowest to highest precedence;
 * the bootstrap address is set separately by each client and can itself be overridden here.
 */
object ClientProperties {

  /**
   * Consumer properties: the library's defaults, then `config.customConsumerProperties`, then
   * the per-call `consumerProperties`. The defaults make every consumer a one-shot read of what's
   * already on the topic (a fresh `group.id`, `earliest`), mirroring embedded-kafka; an explicit
   * `enable.auto.commit` in either custom map wins over the `autoCommit` argument.
   */
  def consumer(autoCommit: Boolean, consumerProperties: Map[String, String] = Map.empty)(
    implicit config: C
  ): Map[String, String] =
    Map(
      ConsumerConfig.GROUP_ID_CONFIG           -> s"testcontainers-scala-kafka-utils-${UUID.randomUUID()}",
      ConsumerConfig.AUTO_OFFSET_RESET_CONFIG  -> "earliest",
      ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG -> autoCommit.toString
    ) ++ config.customConsumerProperties ++ consumerProperties

  /** Admin client properties: `config.customAdminProperties`. */
  def admin(implicit config: C): Map[String, String] = config.customAdminProperties
}
