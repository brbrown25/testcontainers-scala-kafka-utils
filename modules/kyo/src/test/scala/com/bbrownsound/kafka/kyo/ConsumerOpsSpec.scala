package com.bbrownsound.kafka.kyo

import cats.effect.unsafe.implicits.global
import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import org.apache.kafka.clients.consumer.ConsumerConfig
import kyo.*

import scala.concurrent.duration.FiniteDuration

import java.util.UUID
import java.util.concurrent.TimeUnit.SECONDS

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.kyo.ops.KyoTestContainersKafka

/**
 * Mirrors core's ConsumerOpsSpec; the only difference is the run boundary: Kyo's `Cats.run` +
 * `unsafeRunSync`, instead of cats-effect's `unsafeRunSync` directly.
 */
class ConsumerOpsSpec extends munit.FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"consumer-ops-${UUID.randomUUID()}"

  private def run[A](v: => A < (Abort[Throwable] & Async)): A = Cats.run(v).unsafeRunSync()

  test("consumeFirstStringMessageFrom returns the first message published to the topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val received = run(for {
        _        <- KyoTestContainersKafka.publishStringMessageToKafka(topic, "first")
        received <- KyoTestContainersKafka.consumeFirstStringMessageFrom(topic)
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
        _        <- Kyo.foreachDiscard(messages)(KyoTestContainersKafka.publishStringMessageToKafka(topic, _))
        received <- KyoTestContainersKafka.consumeNumberStringMessagesFrom(topic, messages.size)
      } yield received)
      assertEquals(received.sorted, messages.sorted)
    }
  }

  test("consumeFirstMessageFrom and consumeFirstKeyedMessageFrom read the same published message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val (value, keyed) = run(for {
        _     <- KyoTestContainersKafka.publishToKafka(topic, "key", "value")
        value <- KyoTestContainersKafka.consumeFirstMessageFrom[String](topic)
        keyed <- KyoTestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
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
        _      <- KyoTestContainersKafka.publishToKafka(topic, messages)
        values <- KyoTestContainersKafka.consumeNumberMessagesFrom[String](topic, messages.size)
        keyed  <- KyoTestContainersKafka.consumeNumberKeyedMessagesFrom[String, String](topic, messages.size)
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
        _       <- KyoTestContainersKafka.publishToKafka(topicA, "a-key", "a-value")
        _       <- KyoTestContainersKafka.publishToKafka(topicB, "b-key", "b-value")
        byTopic <- KyoTestContainersKafka.consumeNumberMessagesFromTopics[String](Set(topicA, topicB), 2)
        keyedByTopic <-
          KyoTestContainersKafka.consumeNumberKeyedMessagesFromTopics[String, String](Set(topicA, topicB), 2)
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
        _ <- KyoTestContainersKafka.publishStringMessageToKafka(topic, "only-one")
        received <- KyoTestContainersKafka.consumeNumberStringMessagesFrom(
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
        _          <- KyoTestContainersKafka.publishStringMessageToKafka(topic, "first-batch")
        firstRead  <- KyoTestContainersKafka.consumeNumberStringMessagesFrom(topic, 1, autoCommit = true)
        _          <- KyoTestContainersKafka.publishStringMessageToKafka(topic, "second-batch")
        secondRead <- KyoTestContainersKafka.consumeNumberStringMessagesFrom(topic, 1, autoCommit = true)
      } yield (firstRead, secondRead))
      assertEquals(firstRead, List("first-batch"))
      assertEquals(secondRead, List("second-batch"))
    }
  }

  test("withConsumer exposes the underlying consumer for ad-hoc subscribe/poll calls") {
    withContainers { kafka =>
      // Unlike the convenience methods above, `withConsumer` doesn't default `group.id`/`auto.offset.reset`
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
        _ <- KyoTestContainersKafka.publishStringMessageToKafka(topic, "only-one")
        received <- KyoTestContainersKafka.withConsumer[String, String, String] { consumer =>
                      Cats.get(
                        consumer.subscribeTo(topic) *>
                          consumer.stream.take(1).map(_.record.value).compile.lastOrError
                      )
                    }
      } yield received)
      assertEquals(received, "only-one")
    }
  }
}
