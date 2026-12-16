# testcontainers-scala-kafka-utils

[![Maven Central (core)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-core_2.13?label=maven%20central%20%28core%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-core_2.13)
[![Maven Central (ce)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-ce_2.13?label=maven%20central%20%28ce%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-ce_2.13)
[![Maven Central (zio)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-zio_2.13?label=maven%20central%20%28zio%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-zio_2.13)
[![Maven Central (kyo)](https://img.shields.io/maven-central/v/com.bbrownsound/testcontainers-scala-kafka-utils-kyo_3?label=maven%20central%20%28kyo%29)](https://central.sonatype.com/artifact/com.bbrownsound/testcontainers-scala-kafka-utils-kyo_3)
[![Snapshots](https://img.shields.io/badge/snapshots-Sonatype%20Central-green)](https://central.sonatype.com/repository/maven-snapshots/)
[![CI](https://github.com/brbrown25/testcontainers-scala-kafka-utils/actions/workflows/ci.yml/badge.svg)](https://github.com/brbrown25/testcontainers-scala-kafka-utils/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/brbrown25/testcontainers-scala-kafka-utils/graph/badge.svg)](https://codecov.io/gh/brbrown25/testcontainers-scala-kafka-utils)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://opensource.org/licenses/MIT)
[![GitHub release](https://img.shields.io/github/v/release/brbrown25/testcontainers-scala-kafka-utils)](https://github.com/brbrown25/testcontainers-scala-kafka-utils/releases)

A library which takes inspiration from [embedded kafka](
https://github.com/embeddedkafka/embedded-kafka)

At it's core it provides similarly named functions
which can be utilized with test containers to proved a
smooth experience. Initially this will focus on support for fs2 kafka integration but will branch out to support vanilla and zio.