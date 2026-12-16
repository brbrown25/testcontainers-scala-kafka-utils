package com.bbrownsound.kafka.ce

import cats.data.NonEmptyList
import cats.effect.IO
import cats.implicits._
import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import munit.CatsEffectSuite
import org.apache.kafka.clients.consumer.ConsumerConfig

import scala.concurrent.duration._

import java.util.UUID

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.ce.ops.UnsafeTestContainersKafka
import com.bbrownsound.kafka.ops.Serdes._

class ConsumerOpsSpec extends CatsEffectSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"consumer-ops-${UUID.randomUUID()}"

  test("consumeFirstStringMessageFrom returns the first message published to the topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _        <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "first")
        received <- TestContainersKafka.consumeFirstStringMessageFrom[IO](topic)
      } yield assertEquals(received, "first")
    }
  }

  test("consumeNumberStringMessagesFrom returns every one of the N published messages, not just the last") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = List("one", "two", "three")
      for {
        _        <- messages.traverse_(TestContainersKafka.publishStringMessageToKafka[IO](topic, _))
        received <- TestContainersKafka.consumeNumberStringMessagesFrom[IO](topic, messages.size)
      } yield assertEquals(received.sorted, messages.sorted)
    }
  }

  test("consumeFirstMessageFrom and consumeFirstKeyedMessageFrom read the same published message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _     <- TestContainersKafka.publishToKafka[IO, String, String](topic, "key", "value")
        value <- TestContainersKafka.consumeFirstMessageFrom[IO, String](topic)
        keyed <- TestContainersKafka.consumeFirstKeyedMessageFrom[IO, String, String](topic)
      } yield {
        assertEquals(value, "value")
        assertEquals(keyed, ("key", "value"))
      }
    }
  }

  test("consumeNumberMessagesFrom and consumeNumberKeyedMessagesFrom return every published message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = List("k1" -> "v1", "k2" -> "v2", "k3" -> "v3")
      for {
        _      <- TestContainersKafka.publishToKafka[IO, String, String](topic, messages)
        values <- TestContainersKafka.consumeNumberMessagesFrom[IO, String](topic, messages.size)
        keyed  <- TestContainersKafka.consumeNumberKeyedMessagesFrom[IO, String, String](topic, messages.size)
      } yield {
        assertEquals(values.sorted, messages.map(_._2).sorted)
        assertEquals(keyed.sortBy(_._1), messages.sortBy(_._1))
      }
    }
  }

  test("consumeNumberMessagesFromTopics and consumeNumberKeyedMessagesFromTopics aggregate across topics") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topicA                                     = newTopic()
      val topicB                                     = newTopic()
      for {
        _       <- TestContainersKafka.publishToKafka[IO, String, String](topicA, "a-key", "a-value")
        _       <- TestContainersKafka.publishToKafka[IO, String, String](topicB, "b-key", "b-value")
        byTopic <- TestContainersKafka.consumeNumberMessagesFromTopics[IO, String](Set(topicA, topicB), 2)
        keyedByTopic <-
          TestContainersKafka.consumeNumberKeyedMessagesFromTopics[IO, String, String](Set(topicA, topicB), 2)
      } yield {
        assertEquals(byTopic.getOrElse(topicA, Nil), List("a-value"))
        assertEquals(byTopic.getOrElse(topicB, Nil), List("b-value"))
        assertEquals(keyedByTopic.getOrElse(topicA, Nil), List(("a-key", "a-value")))
        assertEquals(keyedByTopic.getOrElse(topicB, Nil), List(("b-key", "b-value")))
      }
    }
  }

  test("consumeNumberStringMessagesFrom does not hang past its timeout when fewer than N messages are published") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _        <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "only-one")
        received <- TestContainersKafka.consumeNumberStringMessagesFrom[IO](topic, number = 2, timeout = 2.seconds)
      } yield assertEquals(received, List("only-one"))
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
      for {
        _          <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "first-batch")
        firstRead  <- TestContainersKafka.consumeNumberStringMessagesFrom[IO](topic, 1, autoCommit = true)
        _          <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "second-batch")
        secondRead <- TestContainersKafka.consumeNumberStringMessagesFrom[IO](topic, 1, autoCommit = true)
      } yield {
        assertEquals(firstRead, List("first-batch"))
        assertEquals(secondRead, List("second-batch"))
      }
    }
  }

  test("unsafeConsumeFirstStringMessageFrom / unsafeConsumeNumberStringMessagesFrom read what was published") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      UnsafeTestContainersKafka.unsafePublishStringMessageToKafka(topic, "only-one")
      assertEquals(UnsafeTestContainersKafka.unsafeConsumeFirstStringMessageFrom(topic), "only-one")
      assertEquals(UnsafeTestContainersKafka.unsafeConsumeNumberStringMessagesFrom(topic, 1), List("only-one"))
    }
  }

  test("unsafeConsumeNumberMessagesFromTopics / unsafeConsumeNumberKeyedMessagesFromTopics aggregate across topics") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topicA                                     = newTopic()
      val topicB                                     = newTopic()
      UnsafeTestContainersKafka.unsafePublishToKafka[String, String](topicA, "a-key", "a-value")
      UnsafeTestContainersKafka.unsafePublishToKafka[String, String](topicB, "b-key", "b-value")
      val byTopic = UnsafeTestContainersKafka.unsafeConsumeNumberMessagesFromTopics[String](Set(topicA, topicB), 2)
      val keyedByTopic =
        UnsafeTestContainersKafka.unsafeConsumeNumberKeyedMessagesFromTopics[String, String](Set(topicA, topicB), 2)
      assertEquals(byTopic.getOrElse(topicA, Nil), List("a-value"))
      assertEquals(byTopic.getOrElse(topicB, Nil), List("b-value"))
      assertEquals(keyedByTopic.getOrElse(topicA, Nil), List(("a-key", "a-value")))
      assertEquals(keyedByTopic.getOrElse(topicB, Nil), List(("b-key", "b-value")))
    }
  }

  test("unsafeConsumeFirstMessageFrom / unsafeConsumeNumberMessagesFrom read values via core's blocking ops") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      UnsafeTestContainersKafka.unsafePublishToKafka[String, String](topic, List("k1" -> "v1", "k2" -> "v2"))
      assertEquals(UnsafeTestContainersKafka.unsafeConsumeFirstMessageFrom[String](topic), "v1")
      assertEquals(
        UnsafeTestContainersKafka.unsafeConsumeNumberMessagesFrom[String](topic, 2).sorted,
        List("v1", "v2")
      )
    }
  }

  test("unsafeWithConsumer exposes core's raw consumer for ad-hoc subscribe/poll calls") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(
        kafka.bootstrapServers,
        customConsumerProperties = Map(
          ConsumerConfig.GROUP_ID_CONFIG          -> s"unsafe-with-consumer-${UUID.randomUUID()}",
          ConsumerConfig.AUTO_OFFSET_RESET_CONFIG -> "earliest"
        )
      )
      val topic = newTopic()
      UnsafeTestContainersKafka.unsafePublishStringMessageToKafka(topic, "ad-hoc")
      val received = UnsafeTestContainersKafka.unsafeWithConsumer[String, String, List[String]] { consumer =>
        consumer.subscribe(java.util.Collections.singletonList(topic))
        Iterator
          .continually(consumer.poll(java.time.Duration.ofSeconds(1)))
          .take(30)
          .map(_.records(topic).iterator())
          .collectFirst { case it if it.hasNext => List(it.next().value()) }
          .getOrElse(Nil)
      }
      assertEquals(received, List("ad-hoc"))
    }
  }

  test("consumeNumberMessagesFromTopics fails in F, without touching the broker, when given no topics") {
    implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig("localhost:0")
    TestContainersKafka
      .consumeNumberMessagesFromTopics[IO, String](Set.empty, 1)
      .attempt
      .map {
        case Left(e: IllegalArgumentException) => assertEquals(e.getMessage, "topics must not be empty")
        case other                             => fail(s"expected IllegalArgumentException, got $other")
      }
  }

  test("per-call consumerProperties set the group, so autoCommit = true resumes where the last read stopped") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val group = Map(ConsumerConfig.GROUP_ID_CONFIG -> s"per-call-${UUID.randomUUID()}")
      for {
        _ <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "first")
        first <- TestContainersKafka
                   .consumeNumberStringMessagesFrom[IO](topic, 1, autoCommit = true, consumerProperties = group)
        _ <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "second")
        second <- TestContainersKafka
                    .consumeNumberStringMessagesFrom[IO](topic, 1, autoCommit = true, consumerProperties = group)
      } yield {
        assertEquals(first, List("first"))
        assertEquals(second, List("second"))
      }
    }
  }

  test("withConsumer starts from the consume* defaults, reading from the start with no custom properties") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _ <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "already-there")
        received <- TestContainersKafka.withConsumer[IO, String, String, String] { consumer =>
                      consumer.subscribeTo(topic) >> consumer.records.map(_.record.value).take(1).compile.lastOrError
                    }
      } yield assertEquals(received, "already-there")
    }
  }

  test("withConsumer exposes the underlying consumer for ad-hoc subscribe/poll calls") {
    withContainers { kafka =>
      // withConsumer is a raw escape hatch: unlike the consume* helpers, it sets no group.id or
      // auto.offset.reset for you, so the caller supplies both here via customConsumerProperties.
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(
        kafka.bootstrapServers,
        customConsumerProperties = Map(
          ConsumerConfig.GROUP_ID_CONFIG          -> s"with-consumer-${UUID.randomUUID()}",
          ConsumerConfig.AUTO_OFFSET_RESET_CONFIG -> "earliest"
        )
      )
      val topic = newTopic()
      for {
        _ <- TestContainersKafka.publishStringMessageToKafka[IO](topic, "ad-hoc")
        received <- TestContainersKafka.withConsumer[IO, String, String, String] { consumer =>
                      consumer.subscribe(NonEmptyList.one(topic)) *>
                        consumer.records.map(_.record.value).take(1).compile.lastOrError
                    }
      } yield assertEquals(received, "ad-hoc")
    }
  }
}
