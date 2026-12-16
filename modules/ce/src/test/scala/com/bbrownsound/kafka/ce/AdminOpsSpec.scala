package com.bbrownsound.kafka.ce

import cats.effect.IO
import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import munit.CatsEffectSuite

import java.util.UUID

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.ce.ops.TestContainersKafka
import com.bbrownsound.kafka.ce.ops.UnsafeTestContainersKafka

class AdminOpsSpec extends CatsEffectSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"admin-ops-${UUID.randomUUID()}"

  private def listTopicNames(implicit config: TestContainersKafkaConfig): IO[Set[String]] =
    TestContainersKafka.withAdminClient[IO, Set[String]](_.listTopics.names)

  test("createCustomTopic creates a topic visible to the admin client") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _     <- TestContainersKafka.createCustomTopic[IO](topic, partitions = 3)
        names <- listTopicNames
      } yield assert(names.contains(topic), s"$names did not contain $topic")
    }
  }

  test("createCustomTopics creates every requested topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topics                                     = List(newTopic(), newTopic())
      for {
        _     <- TestContainersKafka.createCustomTopics[IO](topics)
        names <- listTopicNames
      } yield assert(topics.forall(names.contains), s"$names did not contain all of $topics")
    }
  }

  test("deleteTopic removes a previously created topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      for {
        _     <- TestContainersKafka.createCustomTopic[IO](topic)
        _     <- TestContainersKafka.deleteTopic[IO](topic)
        names <- listTopicNames
      } yield assert(!names.contains(topic), s"$names still contained $topic")
    }
  }

  test("deleteTopics removes every requested topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topics                                     = List(newTopic(), newTopic())
      for {
        _     <- TestContainersKafka.createCustomTopics[IO](topics)
        _     <- TestContainersKafka.deleteTopics[IO](topics)
        names <- listTopicNames
      } yield assert(!topics.exists(names.contains), s"$names still contained some of $topics")
    }
  }

  test("unsafeCreateCustomTopic / unsafeDeleteTopic round-trip via the blocking entry point") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()

      UnsafeTestContainersKafka.unsafeCreateCustomTopic(topic)
      val afterCreate = listTopicNames.unsafeRunSync()
      assert(afterCreate.contains(topic), s"$afterCreate did not contain $topic")

      UnsafeTestContainersKafka.unsafeDeleteTopic(topic)
      val afterDelete = listTopicNames.unsafeRunSync()
      assert(!afterDelete.contains(topic), s"$afterDelete still contained $topic")
    }
  }

  test("unsafeCreateCustomTopics / unsafeDeleteTopics round-trip via the blocking entry point") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topics                                     = List(newTopic(), newTopic())

      UnsafeTestContainersKafka.unsafeCreateCustomTopics(topics)
      val afterCreate = listTopicNames.unsafeRunSync()
      assert(topics.forall(afterCreate.contains), s"$afterCreate did not contain all of $topics")

      UnsafeTestContainersKafka.unsafeDeleteTopics(topics)
      val afterDelete = listTopicNames.unsafeRunSync()
      assert(!topics.exists(afterDelete.contains), s"$afterDelete still contained some of $topics")
    }
  }
}
