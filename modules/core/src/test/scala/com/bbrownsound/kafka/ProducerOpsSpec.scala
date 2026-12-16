package com.bbrownsound.kafka

import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import munit.FunSuite
import org.apache.kafka.clients.producer.ProducerRecord

import java.util.UUID

import com.bbrownsound.kafka.ops.Serdes._
import com.bbrownsound.kafka.ops.TestContainersKafka

class ProducerOpsSpec extends FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"producer-ops-${UUID.randomUUID()}"

  test("publishStringMessageToKafka produces a message with an empty key, consumable afterwards") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.publishStringMessageToKafka(topic, "hello")
      val received = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      assertEquals(received, ("", "hello"))
    }
  }

  test("publishToKafka (single keyed message) produces exactly one message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.publishToKafka(topic, "key", "value")
      val received = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      assertEquals(received, ("key", "value"))
    }
  }

  test("publishToKafka (batch of messages) produces every message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = List("a" -> "1", "b" -> "2", "c" -> "3")
      TestContainersKafka.publishToKafka(topic, messages)
      val received = TestContainersKafka.consumeNumberKeyedMessagesFrom[String, String](topic, messages.size)
      assertEquals(received.toSet, messages.toSet)
    }
  }

  test("publishToKafka (producer record) produces to the given topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val record                                      = new ProducerRecord[String, String](topic, "key", "value")
      TestContainersKafka.publishToKafka(record)
      val received = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      assertEquals(received, ("key", "value"))
    }
  }

  test("withProducer exposes the underlying producer for ad-hoc produce calls") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.withProducer[String, String, Unit] { producer =>
        producer.send(new ProducerRecord(topic, "key", "value")).get()
        ()
      }
      val received = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      assertEquals(received, ("key", "value"))
    }
  }

  test("producer exposes a raw producer the caller must close themselves") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val p                                           = TestContainersKafka.producer[String, String]
      try p.send(new ProducerRecord(topic, "key", "value")).get()
      finally p.close()
      val received = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      assertEquals(received, ("key", "value"))
    }
  }
}
