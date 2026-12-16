package com.bbrownsound.kafka.ce

package object ops {
  trait UnsafeOps extends UnsafeProducerOps with UnsafeConsumerOps with UnsafeAdminOps
  trait SafeOps extends ProducerOps with ConsumerOps with AdminOps

  /** Ad-hoc, non-mixin entry point for the IO-blocking ops; mix [[UnsafeOps]] in instead to avoid repeating `TestContainersKafka.` */
  object UnsafeTestContainersKafka extends UnsafeOps

  /** Ad-hoc, non-mixin entry point for the `F[_]: Async` ops; mix [[SafeOps]] in instead to avoid repeating `TestContainersKafka.` */
  object TestContainersKafka extends SafeOps
}
