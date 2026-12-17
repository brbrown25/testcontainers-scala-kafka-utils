import sbt._

object Dependencies {
  object Versions {
    val cats              = "2.9.0"
    val catsEffect        = "3.5.4"
    val fs2               = "3.16.0"
    val fs2Kafka          = "3.5.1"
    val kafkaClients      = "3.7.0"
    val munit             = "1.3.6"
    val munitCatsEffect   = "2.2.1"
    val munitScalaCheck   = "1.3.1" // decoupled from munit's own versioning since munit 1.0 (scalameta/munit#762)
    val slf4j             = "1.7.35"
    val testcontainers    = "0.43.6" // last release before 0.44.0's testcontainers-java v2 jump -- see issue #50
    val collectionsCompat = "2.9.0"
    val zio               = "2.1.27"
    val zioInteropCats    = "23.1.0.15"
    val kyo               = "1.0.0-RC5" // kyo-cats lags kyo-core; RC5 is the newest where both are published
  }

  lazy val catsCore            = "org.typelevel"          %% "cats-core"                  % Versions.cats
  lazy val catsEffect          = "org.typelevel"          %% "cats-effect"                % Versions.catsEffect
  lazy val catsEffectKernel    = "org.typelevel"          %% "cats-effect-kernel"         % Versions.catsEffect
  lazy val catsFree            = "org.typelevel"          %% "cats-free"                  % Versions.cats
  lazy val catsKernel          = "org.typelevel"          %% "cats-kernel"                % Versions.cats
  lazy val fs2Core             = "co.fs2"                 %% "fs2-core"                   % Versions.fs2
  lazy val fs2Kafka            = "com.github.fd4s"        %% "fs2-kafka"                  % Versions.fs2Kafka
  lazy val kafkaClients        = "org.apache.kafka"        % "kafka-clients"              % Versions.kafkaClients
  lazy val munit               = "org.scalameta"          %% "munit"                      % Versions.munit
  lazy val munitCatsEffect     = "org.typelevel"          %% "munit-cats-effect"          % Versions.munitCatsEffect
  lazy val munitScalaCheck     = "org.scalameta"          %% "munit-scalacheck"           % Versions.munitScalaCheck
  lazy val slf4jApi            = "org.slf4j"               % "slf4j-api"                  % Versions.slf4j
  lazy val slf4jSimple         = "org.slf4j"               % "slf4j-simple"               % Versions.slf4j
  lazy val testcontainersKafka = "com.dimafeng"           %% "testcontainers-scala-kafka" % Versions.testcontainers
  lazy val testcontainersMunit = "com.dimafeng"           %% "testcontainers-scala-munit" % Versions.testcontainers
  lazy val collectionsCompat   = "org.scala-lang.modules" %% "scala-collection-compat"    % Versions.collectionsCompat
  lazy val zio                 = "dev.zio"                %% "zio"                        % Versions.zio
  lazy val zioInteropCats      = "dev.zio"                %% "zio-interop-cats"           % Versions.zioInteropCats
  lazy val kyoCore             = "io.getkyo"              %% "kyo-core"                   % Versions.kyo
  lazy val kyoCats             = "io.getkyo"              %% "kyo-cats"                   % Versions.kyo
  lazy val coreDeps = Seq(
    kafkaClients,
    collectionsCompat
  )

  lazy val ceDeps = Seq(
    catsCore,
    catsEffect,
    fs2Core,
    fs2Kafka,
    kafkaClients,
    collectionsCompat
  )

  lazy val testDeps = Seq(
    munit,
    munitCatsEffect,
    munitScalaCheck,
    testcontainersKafka,
    testcontainersMunit,
    slf4jSimple
  ).map(_ % "test")

  // Compile-scoped (not test-scoped like testDeps): mdoc compiles docs/content's code fences as
  // ordinary main sources, so testcontainers-scala-kafka needs to be reachable outside Test.
  lazy val docsDeps = Seq(
    testcontainersKafka,
    slf4jSimple
  )

  lazy val zioDeps = Seq(
    zio,
    zioInteropCats
  )
  lazy val kyoDeps = Seq(
    kyoCore,
    kyoCats
  )
}
