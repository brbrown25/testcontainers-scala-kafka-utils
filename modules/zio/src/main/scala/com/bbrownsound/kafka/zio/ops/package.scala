package com.bbrownsound.kafka.zio

import zio._

import com.bbrownsound.kafka.types._

package object ops {

  /** The ZIO-idiomatic, `Task`-based variants of every op, mixed into one trait. */
  trait SafeOps extends ProducerOps with ConsumerOps with AdminOps

  /**
   * Ad-hoc, non-mixin entry point for the ZIO-idiomatic ops; mix [[SafeOps]] in instead to avoid
   * repeating `ZioTestContainersKafka.`.
   */
  object ZioTestContainersKafka extends SafeOps {

    /**
     * Lifts a (possibly lazily-failing) [[com.bbrownsound.kafka.TestContainersKafkaConfig]] into a
     * `ZLayer`, for callers who want it provided via ZIO's environment rather than as an implicit
     * parameter. `config` is call-by-name so constructing it (e.g. reading a not-yet-started
     * container's `bootstrapServers`) fails into the `Throwable` channel instead of throwing
     * during layer construction.
     */
    def configLayer(config: => C): ZLayer[Any, Throwable, C] = ZLayer(ZIO.attempt(config))
  }
}
