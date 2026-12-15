package com.bbrownsound.kafka.zio

import com.dimafeng.testcontainers.KafkaContainer
import com.dimafeng.testcontainers.munit.TestContainerForAll
import zio._

import java.util.UUID

import com.bbrownsound.kafka.TestContainersKafkaConfig
import com.bbrownsound.kafka.zio.ops.ZioTestContainersKafka

/**
 * Mirrors core's AdminOpsSpec; the only difference is the run boundary: ZIO's `Runtime` instead
 * of cats-effect's `unsafeRunSync`.
 */
class AdminOpsSpec extends munit.FunSuite with TestContainerForAll {
  override val containerDef: KafkaContainer.Def = KafkaContainer.Def()

  private def newTopic(): String = s"admin-ops-${UUID.randomUUID()}"

  private def run[A](task: Task[A]): A =
    Unsafe.unsafe(implicit unsafe => Runtime.default.unsafe.run(task).getOrThrowFiberFailure())

  private def listTopicNames(implicit config: TestContainersKafkaConfig): Task[Set[String]] =
    ZIO.scoped(ZioTestContainersKafka.adminClient.flatMap(_.listTopics.names))

  test("createCustomTopic creates a topic visible to the admin client") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val names = run(for {
        _     <- ZioTestContainersKafka.createCustomTopic(topic, partitions = 3)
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
        _     <- ZioTestContainersKafka.createCustomTopics(topics)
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
        _     <- ZioTestContainersKafka.createCustomTopic(topic)
        _     <- ZioTestContainersKafka.deleteTopic(topic)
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
        _     <- ZioTestContainersKafka.createCustomTopics(topics)
        _     <- ZioTestContainersKafka.deleteTopics(topics)
        names <- listTopicNames
      } yield names)
      assert(!topics.exists(names.contains), s"$names still contained some of $topics")
    }
  }

  test("adminClient exposes the same client the other ops use, as a scoped resource") {
    withContainers { kafka =>
      implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(kafka.bootstrapServers)
      val topic                                      = newTopic()
      val names = run(for {
        _     <- ZioTestContainersKafka.createCustomTopic(topic)
        names <- ZIO.scoped(ZioTestContainersKafka.adminClient.flatMap(_.listTopics.names))
      } yield names)
      assert(names.contains(topic), s"$names did not contain $topic")
    }
  }

  test("configLayer provides a config lifted from the environment instead of an implicit") {
    withContainers { kafka =>
      val topic = newTopic()
      val names = run(
        ZIO
          .serviceWithZIO[TestContainersKafkaConfig] { implicit config =>
            for {
              _     <- ZioTestContainersKafka.createCustomTopic(topic)
              names <- listTopicNames
            } yield names
          }
          .provideLayer(
            ZioTestContainersKafka.configLayer(TestContainersKafkaConfig(kafka.bootstrapServers))
          )
      )
      assert(names.contains(topic), s"$names did not contain $topic")
    }
  }

  test("configLayer surfaces a failing config construction in the ZIO error channel, not as a thrown exception") {
    val boom = new RuntimeException("boom")
    val exit = Unsafe.unsafe { implicit unsafe =>
      Runtime.default.unsafe.run(
        ZIO
          .serviceWithZIO[TestContainersKafkaConfig](_ => ZIO.unit)
          .provideLayer(ZioTestContainersKafka.configLayer(throw boom))
      )
    }
    assert(exit.isFailure, s"expected a failed Exit, got $exit")
  }
}
