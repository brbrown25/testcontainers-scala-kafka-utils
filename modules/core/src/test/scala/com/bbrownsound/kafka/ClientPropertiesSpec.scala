package com.bbrownsound.kafka

import munit.FunSuite
import org.apache.kafka.clients.consumer.ConsumerConfig

import com.bbrownsound.kafka.ops.ClientProperties

class ClientPropertiesSpec extends FunSuite {
  private val GroupId    = ConsumerConfig.GROUP_ID_CONFIG
  private val Offset     = ConsumerConfig.AUTO_OFFSET_RESET_CONFIG
  private val AutoCommit = ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG

  test("consumer defaults to a fresh group, earliest, and enable.auto.commit from autoCommit") {
    implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig("localhost:9092")
    val first                                      = ClientProperties.consumer(autoCommit = true)
    val second                                     = ClientProperties.consumer(autoCommit = false)
    assert(first(GroupId).startsWith("testcontainers-scala-kafka-utils-"))
    assertNotEquals(first(GroupId), second(GroupId))
    assertEquals(first(Offset), "earliest")
    assertEquals(first(AutoCommit), "true")
    assertEquals(second(AutoCommit), "false")
  }

  test("customConsumerProperties override the defaults, including enable.auto.commit") {
    implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(
      "localhost:9092",
      customConsumerProperties = Map(GroupId -> "custom", Offset -> "latest", AutoCommit -> "true")
    )
    val props = ClientProperties.consumer(autoCommit = false)
    assertEquals(props(GroupId), "custom")
    assertEquals(props(Offset), "latest")
    assertEquals(props(AutoCommit), "true")
  }

  test("per-call consumerProperties override customConsumerProperties") {
    implicit val config: TestContainersKafkaConfig = TestContainersKafkaConfig(
      "localhost:9092",
      customConsumerProperties = Map(GroupId -> "custom", ConsumerConfig.MAX_POLL_RECORDS_CONFIG -> "10")
    )
    val props = ClientProperties.consumer(autoCommit = false, Map(GroupId -> "per-call"))
    assertEquals(props(GroupId), "per-call")
    assertEquals(props(ConsumerConfig.MAX_POLL_RECORDS_CONFIG), "10")
  }

  test("admin returns customAdminProperties") {
    implicit val config: TestContainersKafkaConfig =
      TestContainersKafkaConfig("localhost:9092", customAdminProperties = Map("client.id" -> "admin-under-test"))
    assertEquals(ClientProperties.admin, Map("client.id" -> "admin-under-test"))
  }
}
