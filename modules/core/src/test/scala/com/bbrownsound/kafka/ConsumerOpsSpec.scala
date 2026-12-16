package com.bbrownsound.kafka

import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import munit.FunSuite
import org.apache.kafka.clients.consumer.ConsumerConfig

import scala.concurrent.duration._

import java.time.Duration
import java.util.UUID

import com.bbrownsound.kafka.ops.Serdes._
import com.bbrownsound.kafka.ops.TestContainersKafka

class ConsumerOpsSpec extends FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"consumer-ops-${UUID.randomUUID()}"

  test("consumeFirstStringMessageFrom returns the first message published to the topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.publishStringMessageToKafka(topic, "first")
      val received = TestContainersKafka.consumeFirstStringMessageFrom(topic)
      assertEquals(received, "first")
    }
  }

  test("consumeNumberStringMessagesFrom returns every one of the N published messages, not just the last") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = List("one", "two", "three")
      messages.foreach(TestContainersKafka.publishStringMessageToKafka(topic, _))
      val received = TestContainersKafka.consumeNumberStringMessagesFrom(topic, messages.size)
      assertEquals(received.sorted, messages.sorted)
    }
  }

  test("consumeFirstMessageFrom and consumeFirstKeyedMessageFrom read the same published message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.publishToKafka(topic, "key", "value")
      val value = TestContainersKafka.consumeFirstMessageFrom[String](topic)
      val keyed = TestContainersKafka.consumeFirstKeyedMessageFrom[String, String](topic)
      assertEquals(value, "value")
      assertEquals(keyed, ("key", "value"))
    }
  }

  test("consumeNumberMessagesFrom and consumeNumberKeyedMessagesFrom return every published message") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val messages                                   = List("k1" -> "v1", "k2" -> "v2", "k3" -> "v3")
      TestContainersKafka.publishToKafka(topic, messages)
      val values = TestContainersKafka.consumeNumberMessagesFrom[String](topic, messages.size)
      val keyed  = TestContainersKafka.consumeNumberKeyedMessagesFrom[String, String](topic, messages.size)
      assertEquals(values.sorted, messages.map(_._2).sorted)
      assertEquals(keyed.sortBy(_._1), messages.sortBy(_._1))
    }
  }

  test("consumeNumberMessagesFromTopics and consumeNumberKeyedMessagesFromTopics aggregate across topics") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topicA                                     = newTopic()
      val topicB                                     = newTopic()
      TestContainersKafka.publishToKafka(topicA, "a-key", "a-value")
      TestContainersKafka.publishToKafka(topicB, "b-key", "b-value")
      val byTopic = TestContainersKafka.consumeNumberMessagesFromTopics[String](Set(topicA, topicB), 2)
      val keyedByTopic =
        TestContainersKafka.consumeNumberKeyedMessagesFromTopics[String, String](Set(topicA, topicB), 2)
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
      TestContainersKafka.publishStringMessageToKafka(topic, "only-one")
      val received = TestContainersKafka.consumeNumberStringMessagesFrom(topic, number = 2, timeout = 2.seconds)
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
      TestContainersKafka.publishStringMessageToKafka(topic, "first-batch")
      val firstRead = TestContainersKafka.consumeNumberStringMessagesFrom(topic, 1, autoCommit = true)
      TestContainersKafka.publishStringMessageToKafka(topic, "second-batch")
      val secondRead = TestContainersKafka.consumeNumberStringMessagesFrom(topic, 1, autoCommit = true)
      assertEquals(firstRead, List("first-batch"))
      assertEquals(secondRead, List("second-batch"))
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
      TestContainersKafka.publishStringMessageToKafka(topic, "ad-hoc")
      val received = TestContainersKafka.withConsumer[String, String, String] { consumer =>
        consumer.subscribe(java.util.Collections.singletonList(topic))
        var result: String = null
        while (result == null) {
          val records = consumer.poll(Duration.ofSeconds(5))
          val it      = records.iterator()
          if (it.hasNext) result = it.next().value()
        }
        result
      }
      assertEquals(received, "ad-hoc")
    }
  }

  test("consumer exposes a raw consumer the caller must close themselves") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.publishStringMessageToKafka(topic, "manual-close")
      val c = TestContainersKafka.consumer[String, String]()
      val received =
        try {
          c.subscribe(java.util.Collections.singletonList(topic))
          var result: String = null
          while (result == null) {
            val records = c.poll(Duration.ofSeconds(5))
            val it      = records.iterator()
            if (it.hasNext) result = it.next().value()
          }
          result
        } finally c.close()
      assertEquals(received, "manual-close")
    }
  }
}
