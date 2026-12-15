package com.bbrownsound.kafka.kyo

import cats.effect.unsafe.implicits.global
import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import fs2.kafka.ProducerRecord
import fs2.kafka.ProducerRecords
import kyo.*

import java.util.UUID

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.kyo.ops.KyoTestContainersKafka

/**
 * Mirrors core's ProducerOpsSpec; the only difference is the run boundary: Kyo's `Cats.run` +
 * `unsafeRunSync`, instead of cats-effect's `unsafeRunSync` directly.
 */
class ProducerOpsSpec extends munit.FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"producer-ops-${UUID.randomUUID()}"

  private def run[A](v: => A < (Abort[Throwable] & Async)): A = Cats.run(v).unsafeRunSync()

  test("publishStringMessageToKafka produces a message with an empty key, consumable afterwards") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val (key, value) = run(for {
        _        <- KyoTestContainersKafka.publishStringMessageToKafka(topic, "hello")
        received <- KyoTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      } yield received)
      assertEquals(key, "")
      assertEquals(value, "hello")
    }
  }

  test("publishToKafka (single keyed message) produces exactly one message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val received = run(for {
        _        <- KyoTestContainersKafka.publishToKafka(topic, "key", "value")
        received <- KyoTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      } yield received)
      assertEquals(received, ("key", "value"))
    }
  }

  test("publishToKafka (batch of messages) produces every message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = Seq("a" -> "1", "b" -> "2", "c" -> "3")
      val received = run(for {
        _        <- KyoTestContainersKafka.publishToKafka(topic, messages)
        received <- KyoTestContainersKafka.consumeNumberKeyedMessagesFrom[String, String](topic, messages.size)
      } yield received)
      assertEquals(received.toSet, messages.toSet)
    }
  }

  test("publishToKafka (producer record) produces to the given topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val record                                     = ProducerRecord(topic, "key", "value")
      val received = run(for {
        _        <- KyoTestContainersKafka.publishToKafka(record)
        received <- KyoTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      } yield received)
      assertEquals(received, ("key", "value"))
    }
  }

  test("withProducer exposes the underlying producer for ad-hoc produce calls") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val record                                     = ProducerRecord(topic, "key", "value")
      val received = run(for {
        _ <- KyoTestContainersKafka.withProducer[String, String, Unit] { producer =>
               Cats.get(producer.produce(ProducerRecords.one(record)).flatten).map(_ => ())
             }
        received <- KyoTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      } yield received)
      assertEquals(received, ("key", "value"))
    }
  }
}
