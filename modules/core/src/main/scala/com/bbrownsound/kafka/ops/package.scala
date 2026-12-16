package com.bbrownsound.kafka

package object ops {
  trait Ops extends ProducerOps with ConsumerOps with AdminOps

  /** Ad-hoc, non-mixin entry point for the synchronous ops; mix [[Ops]] in instead to avoid repeating `TestContainersKafka.` */
  object TestContainersKafka extends Ops
}
