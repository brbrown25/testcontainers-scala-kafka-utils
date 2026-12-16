package com.bbrownsound.kafka.ce

import cats.effect.IO
import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import fs2.kafka.ProducerRecord
import fs2.kafka.ProducerRecords
import fs2.kafka.ProducerResult
import munit.CatsEffectSuite

import java.util.UUID

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.ce.ops.UnsafeTestContainersKafka
import com.bbrownsound.kafka.ops.Serdes._

class ProducerOpsSpec extends CatsEffectSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"producer-ops-${UUID.randomUUID()}"

  test("publishStringMessageToKafka produces a message with an empty key, consumable afterwards") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _        <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "hello")
        received <- TestContainersKafka.consumeFirstStringMessageFrom[IO](topic)
      } yield assertEquals(received, "hello")
    }
  }

  test("publishToKafka (single keyed message) produces exactly one message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _        <- TestContainersKafka.publishToKafka[IO, String, String](topic, "key", "value")
        received <- TestContainersKafka.consumeFirstKeyedMessageFrom[IO, String, String](topic)
      } yield assertEquals(received, ("key", "value"))
    }
  }

  test("publishToKafka (batch of messages) produces every message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = Seq("k1" -> "v1", "k2" -> "v2", "k3" -> "v3")
      for {
        _        <- TestContainersKafka.publishToKafka[IO, String, String](topic, messages)
        received <- TestContainersKafka.consumeNumberKeyedMessagesFrom[IO, String, String](topic, messages.size)
      } yield assertEquals(received.toSet, messages.toSet)
    }
  }

  test("publishToKafka (producer record) produces to the given topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _        <- TestContainersKafka.publishToKafka[IO, String](ProducerRecord(topic, "key", "value"))
        received <- TestContainersKafka.consumeFirstKeyedMessageFrom[IO, String, String](topic)
      } yield assertEquals(received, ("key", "value"))
    }
  }

  test("withProducer exposes the underlying producer for ad-hoc produce calls") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val record                                     = ProducerRecord(topic, "key", "value")
      for {
        _ <- TestContainersKafka
               .withProducer[IO, String, String, ProducerResult[Unit, String, String]] { producer =>
                 producer.produce(ProducerRecords.one(record)).flatten
               }
        received <- TestContainersKafka.consumeFirstKeyedMessageFrom[IO, String, String](topic)
      } yield assertEquals(received, ("key", "value"))
    }
  }

  test("unsafePublishStringMessageToKafka / unsafeConsumeFirstStringMessageFrom round-trip") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      UnsafeTestContainersKafka.unsafePublishStringMessageToKafka(topic, "hello")
      assertEquals(UnsafeTestContainersKafka.unsafeConsumeFirstStringMessageFrom(topic), "hello")
    }
  }

  test("unsafePublishToKafka (keyed) / unsafeConsumeFirstKeyedMessageFrom round-trip") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      UnsafeTestContainersKafka.unsafePublishToKafka[String, String](topic, "key", "value")
      assertEquals(
        UnsafeTestContainersKafka.unsafeConsumeFirstKeyedMessageFrom[String, String](topic),
        ("key", "value")
      )
    }
  }

  test("unsafePublishToKafka (batch) / unsafeConsumeNumberKeyedMessagesFrom round-trip") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = Seq("k1" -> "v1", "k2" -> "v2")
      UnsafeTestContainersKafka.unsafePublishToKafka[String, String](topic, messages)
      val received =
        UnsafeTestContainersKafka.unsafeConsumeNumberKeyedMessagesFrom[String, String](topic, messages.size)
      assertEquals(received.toSet, messages.toSet)
    }
  }

  test("unsafeWithProducer exposes the underlying producer for ad-hoc produce calls") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      UnsafeTestContainersKafka.unsafeWithProducer[String, String, Unit] { producer =>
        producer.send(new org.apache.kafka.clients.producer.ProducerRecord(topic, "key", "value")).get()
        ()
      }
      assertEquals(
        UnsafeTestContainersKafka.unsafeConsumeFirstKeyedMessageFrom[String, String](topic),
        ("key", "value")
      )
    }
  }
}
