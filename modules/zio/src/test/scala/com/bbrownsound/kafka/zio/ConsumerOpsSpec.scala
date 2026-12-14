package com.bbrownsound.kafka.zio

import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import org.apache.kafka.clients.consumer.ConsumerConfig
import zio._
import zio.interop.catz._

import scala.concurrent.duration.FiniteDuration

import java.util.UUID
import java.util.concurrent.TimeUnit.SECONDS

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.zio.ops.ZioTestContainersKafka

/**
 * Mirrors core's ConsumerOpsSpec; the only difference is the run boundary: ZIO's `Runtime` instead
 * of cats-effect's `unsafeRunSync`.
 */
class ConsumerOpsSpec extends munit.FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"consumer-ops-${UUID.randomUUID()}"

  private def run[A](task: Task[A]): A =
    Unsafe.unsafe(implicit unsafe => Runtime.default.unsafe.run(task).getOrThrowFiberFailure())

  test("consumeFirstStringMessageFrom returns the first message published to the topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val received = run(for {
        _        <- ZioTestContainersKafka.publishStringMessageToKafka(topic, "first")
        received <- ZioTestContainersKafka.consumeFirstStringMessageFrom(topic)
      } yield received)
      assertEquals(received, "first")
    }
  }

  test("consumeNumberStringMessagesFrom returns every one of the N published messages, not just the last") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = List("one", "two", "three")
      val received = run(for {
        _        <- ZIO.foreachDiscard(messages)(ZioTestContainersKafka.publishStringMessageToKafka(topic, _))
        received <- ZioTestContainersKafka.consumeNumberStringMessagesFrom(topic, messages.size)
      } yield received)
      assertEquals(received.sorted, messages.sorted)
    }
  }

  test("consumeFirstMessageFrom and consumeFirstKeyedMessageFrom read the same published message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val (value, keyed) = run(for {
        _     <- ZioTestContainersKafka.publishToKafka(topic, "key", "value")
        value <- ZioTestContainersKafka.consumeFirstMessageFrom[String](topic)
        keyed <- ZioTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      } yield (value, keyed))
      assertEquals(value, "value")
      assertEquals(keyed, ("key", "value"))
    }
  }

  test("consumeNumberMessagesFrom and consumeNumberKeyedMessagesFrom return every published message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = List("k1" -> "v1", "k2" -> "v2", "k3" -> "v3")
      val (values, keyed) = run(for {
        _      <- ZioTestContainersKafka.publishToKafka(topic, messages)
        values <- ZioTestContainersKafka.consumeNumberMessagesFrom[String](topic, messages.size)
        keyed  <- ZioTestContainersKafka.consumeNumberKeyedMessagesFrom[String, String](topic, messages.size)
      } yield (values, keyed))
      assertEquals(values.sorted, messages.map(_._2).sorted)
      assertEquals(keyed.sortBy(_._1), messages.sortBy(_._1))
    }
  }

  test("consumeNumberMessagesFromTopics and consumeNumberKeyedMessagesFromTopics aggregate across topics") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topicA                                     = newTopic()
      val topicB                                     = newTopic()
      val (byTopic, keyedByTopic) = run(for {
        _       <- ZioTestContainersKafka.publishToKafka(topicA, "a-key", "a-value")
        _       <- ZioTestContainersKafka.publishToKafka(topicB, "b-key", "b-value")
        byTopic <- ZioTestContainersKafka.consumeNumberMessagesFromTopics[String](Set(topicA, topicB), 2)
        keyedByTopic <-
          ZioTestContainersKafka.consumeNumberKeyedMessagesFromTopics[String, String](Set(topicA, topicB), 2)
      } yield (byTopic, keyedByTopic))
      assertEquals(byTopic.getOrElse(topicA, Nil), List("a-value"))
      assertEquals(byTopic.getOrElse(topicB, Nil), List("b-value"))
      assertEquals(keyedByTopic.getOrElse(topicA, Nil), List(("a-key", "a-value")))
      assertEquals(keyedByTopic.getOrElse(topicB, Nil), List(("b-key", "b-value")))
    }
  }

  test("consumeNumberStringMessagesFrom does not hang past its timeout when fewer than N messages are published") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val received = run(for {
        _ <- ZioTestContainersKafka.publishStringMessageToKafka(topic, "only-one")
        received <- ZioTestContainersKafka.consumeNumberStringMessagesFrom(
                      topic,
                      number = 2,
                      timeout = FiniteDuration(2, SECONDS)
                    )
      } yield received)
      assertEquals(received, List("only-one"))
    }
  }

  test("autoCommit = true commits offsets so a second read with the same group only sees newly published messages") {
    withContainers { kafka =>
      val groupId = s"consumer-ops-autocommit-${UUID.randomUUID()}"
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(
        kafka.bootstrapServers,
        customConsumerProperties = Map(ConsumerConfig.GROUP_ID_CONFIG -> groupId)
      )
      val topic = newTopic()
      val (firstRead, secondRead) = run(for {
        _          <- ZioTestContainersKafka.publishStringMessageToKafka(topic, "first-batch")
        firstRead  <- ZioTestContainersKafka.consumeNumberStringMessagesFrom(topic, 1, autoCommit = true)
        _          <- ZioTestContainersKafka.publishStringMessageToKafka(topic, "second-batch")
        secondRead <- ZioTestContainersKafka.consumeNumberStringMessagesFrom(topic, 1, autoCommit = true)
      } yield (firstRead, secondRead))
      assertEquals(firstRead, List("first-batch"))
      assertEquals(secondRead, List("second-batch"))
    }
  }

  test("consumer exposes the underlying consumer for ad-hoc subscribe/poll calls, as a scoped resource") {
    withContainers { kafka =>
      // Unlike the convenience methods above, `consumer` doesn't default `group.id`/`auto.offset.reset`
      // for you -- it's the ad-hoc escape hatch, so the caller sets consumer config directly.
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(
        kafka.bootstrapServers,
        customConsumerProperties = Map(
          ConsumerConfig.GROUP_ID_CONFIG          -> s"consumer-ops-adhoc-${UUID.randomUUID()}",
          ConsumerConfig.AUTO_OFFSET_RESET_CONFIG -> "earliest"
        )
      )
      val topic = newTopic()
      val received = run(for {
        _ <- ZioTestContainersKafka.publishStringMessageToKafka(topic, "only-one")
        received <- ZIO.scoped {
                      ZioTestContainersKafka.consumer[String, String].flatMap { consumer =>
                        consumer.subscribeTo(topic) *> consumer.stream.take(1).map(_.record.value).compile.lastOrError
                      }
                    }
      } yield received)
      assertEquals(received, "only-one")
    }
  }
}
