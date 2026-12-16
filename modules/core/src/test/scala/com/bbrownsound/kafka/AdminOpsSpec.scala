package com.bbrownsound.kafka

import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import munit.FunSuite

import scala.jdk.CollectionConverters._

import java.util.UUID

import com.bbrownsound.kafka.ops.TestContainersKafka

class AdminOpsSpec extends FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"admin-ops-${UUID.randomUUID()}"

  private def listTopicNames(implicit config: TestContainersKafkaConfig): Set[String] =
    TestContainersKafka.withAdminClient(_.listTopics().names().get()).asScala.toSet

  test("createCustomTopic creates a topic visible to the admin client") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.createCustomTopic(topic, partitions = 3)
      val names = listTopicNames
      assert(names.contains(topic), s"$names did not contain $topic")
    }
  }

  test("createCustomTopics creates every requested topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topics                                     = List(newTopic(), newTopic())
      TestContainersKafka.createCustomTopics(topics)
      val names = listTopicNames
      assert(topics.forall(names.contains), s"$names did not contain all of $topics")
    }
  }

  test("deleteTopic removes a previously created topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      TestContainersKafka.createCustomTopic(topic)
      TestContainersKafka.deleteTopic(topic)
      val names = listTopicNames
      assert(!names.contains(topic), s"$names still contained $topic")
    }
  }

  test("deleteTopics removes every requested topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topics                                     = List(newTopic(), newTopic())
      TestContainersKafka.createCustomTopics(topics)
      TestContainersKafka.deleteTopics(topics)
      val names = listTopicNames
      assert(!topics.exists(names.contains), s"$names still contained some of $topics")
    }
  }

  test("adminClient exposes a raw client the caller must close themselves") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val client                                     = TestContainersKafka.adminClient
      try assert(client.listTopics().names().get() != null)
      finally client.close()
    }
  }
}
