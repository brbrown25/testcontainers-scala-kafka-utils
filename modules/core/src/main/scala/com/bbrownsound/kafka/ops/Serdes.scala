package com.bbrownsound.kafka.ops

import org.apache.kafka.common.serialization.Deserializer
import org.apache.kafka.common.serialization.Serializer
import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.kafka.common.serialization.StringSerializer

/**
 * Ready-made raw Java Kafka serializer/deserializer instances for the types this library's own
 * String-based convenience methods need. `org.apache.kafka.common.serialization.Serializer` is a
 * Java interface with no companion object of its own, so -- unlike fs2-kafka's `Serializer[F, A]`
 * -- there's no automatic implicit-scope lookup for it; `import Serdes._` (or the individual
 * values explicitly) wherever a generic `[K, V]` method is called at `String`.
 */
object Serdes {
  implicit val stringSerializer: Serializer[String]     = new StringSerializer
  implicit val stringDeserializer: Deserializer[String] = new StringDeserializer
}
