package com.bbrownsound.kafka.kyo

package object ops {
  trait SafeOps extends ProducerOps with ConsumerOps with AdminOps

  /**
   * Ad-hoc, non-mixin entry point for the direct-style ops; mix [[SafeOps]] in instead to avoid
   * repeating `KyoTestContainersKafka.`.
   */
  object KyoTestContainersKafka extends SafeOps
}
