package com.bbrownsound.kafka.kyo

package object ops {

  /** The direct-style, Kyo-effect-row variants of every op, mixed into one trait. */
  trait SafeOps extends ProducerOps with ConsumerOps with AdminOps

  /**
   * Ad-hoc, non-mixin entry point for the direct-style ops; mix [[SafeOps]] in instead to avoid
   * repeating `KyoTestContainersKafka.`.
   */
  object KyoTestContainersKafka extends SafeOps
}
