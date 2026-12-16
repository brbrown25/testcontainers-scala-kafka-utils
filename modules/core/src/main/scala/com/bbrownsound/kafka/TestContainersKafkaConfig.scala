package com.bbrownsound.kafka

/**
 * Connection and client settings for a Kafka broker the caller started (e.g. a testcontainers
 * `KafkaContainer`).
 *
 * @param bootstrapServer the broker's bootstrap address
 * @param customBrokerProperties unused: this library connects to a broker, it never starts one.
 *   Configure the broker on the container itself instead. Kept only so existing positional
 *   construction still compiles; it will be removed.
 * @param customProducerProperties applied to every producer, after the bootstrap address
 * @param customConsumerProperties applied to every consumer, after the library's defaults
 *   (a fresh `group.id`, `auto.offset.reset=earliest`, `enable.auto.commit` from `autoCommit`),
 *   so any of those can be overridden here
 * @param customAdminProperties applied to every admin client, after the bootstrap address
 */
case class TestContainersKafkaConfig(
  bootstrapServer: String,
  @deprecated("unused: configure the broker on the container instead", "0.1.0")
  customBrokerProperties: Map[String, String] = Map.empty,
  customProducerProperties: Map[String, String] = Map.empty,
  customConsumerProperties: Map[String, String] = Map.empty,
  customAdminProperties: Map[String, String] = Map.empty
)
