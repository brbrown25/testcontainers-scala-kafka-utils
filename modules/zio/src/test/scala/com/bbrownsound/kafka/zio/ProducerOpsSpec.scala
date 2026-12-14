package com.bbrownsound.kafka.zio

import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import fs2.kafka._
import zio._
import zio.interop.catz._

import java.util.UUID

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.zio.ops.ZioTestContainersKafka

/**
 * Mirrors core's ProducerOpsSpec; the only difference is the run boundary: ZIO's `Runtime` instead
 * of cats-effect's `unsafeRunSync`.
 */
class ProducerOpsSpec extends munit.FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"producer-ops-${UUID.randomUUID()}"

  private def run[A](task: Task[A]): A =
    Unsafe.unsafe(implicit unsafe => Runtime.default.unsafe.run(task).getOrThrowFiberFailure())

  test("publishStringMessageToKafka produces a message with an empty key, consumable afterwards") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val (key, value) = run(for {
        _        <- ZioTestContainersKafka.publishStringMessageToKafka(topic, "hello")
        received <- ZioTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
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
        _        <- ZioTestContainersKafka.publishToKafka(topic, "key", "value")
        received <- ZioTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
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
        _        <- ZioTestContainersKafka.publishToKafka(topic, messages)
        received <- ZioTestContainersKafka.consumeNumberKeyedMessagesFrom[String, String](topic, messages.size)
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
        _        <- ZioTestContainersKafka.publishToKafka(record)
        received <- ZioTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      } yield received)
      assertEquals(received, ("key", "value"))
    }
  }

  test("producer exposes the underlying producer for ad-hoc produce calls, as a scoped resource") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val record                                     = ProducerRecord(topic, "key", "value")
      val received = run(for {
        _ <- ZIO.scoped {
               ZioTestContainersKafka
                 .producer[String, String]
                 .flatMap(producer => producer.produce(ProducerRecords.one(record)).flatten)
             }
        received <- ZioTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      } yield received)
      assertEquals(received, ("key", "value"))
    }
  }
}
