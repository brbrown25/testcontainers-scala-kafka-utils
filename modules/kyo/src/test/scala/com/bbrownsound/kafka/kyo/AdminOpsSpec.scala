package com.bbrownsound.kafka.kyo

import cats.effect.unsafe.implicits.global
import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import kyo.*

import java.util.UUID

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.kyo.ops.KyoTestContainersKafka

/**
 * Mirrors core's AdminOpsSpec; the only difference is the run boundary: Kyo's own `Cats.run`
 * (lowering back to `cats.effect.IO`, same bridge every op already uses) + `unsafeRunSync`,
 * instead of cats-effect's `unsafeRunSync` directly.
 */
class AdminOpsSpec extends munit.FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"admin-ops-${UUID.randomUUID()}"

  private def run[A](v: => A < (Abort[Throwable] & Async)): A = Cats.run(v).unsafeRunSync()

  private def listTopicNames(implicit config: TestContainersKafkaConfig): Set[String] < (Abort[Throwable] & Async) =
    KyoTestContainersKafka.withAdminClient(adminClient => Cats.get(adminClient.listTopics.names))

  test("createCustomTopic creates a topic visible to the admin client") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val names = run(for {
        _     <- KyoTestContainersKafka.createCustomTopic(topic, partitions = 3)
        names <- listTopicNames
      } yield names)
      assert(names.contains(topic), s"$names did not contain $topic")
    }
  }

  test("createCustomTopics creates every requested topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topics                                     = List(newTopic(), newTopic())
      val names = run(for {
        _     <- KyoTestContainersKafka.createCustomTopics(topics)
        names <- listTopicNames
      } yield names)
      assert(topics.forall(names.contains), s"$names did not contain all of $topics")
    }
  }

  test("deleteTopic removes a previously created topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val names = run(for {
        _     <- KyoTestContainersKafka.createCustomTopic(topic)
        _     <- KyoTestContainersKafka.deleteTopic(topic)
        names <- listTopicNames
      } yield names)
      assert(!names.contains(topic), s"$names still contained $topic")
    }
  }

  test("deleteTopics removes every requested topic") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topics                                     = List(newTopic(), newTopic())
      val names = run(for {
        _     <- KyoTestContainersKafka.createCustomTopics(topics)
        _     <- KyoTestContainersKafka.deleteTopics(topics)
        names <- listTopicNames
      } yield names)
      assert(!topics.exists(names.contains), s"$names still contained some of $topics")
    }
  }
}
