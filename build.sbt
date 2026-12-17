lazy val Scala212 = "2.12.17"
lazy val Scala213 = "2.13.18"
lazy val Scala3   = "3.3.9"
// kyo-core/kyo-cats 1.0.0-RC5 were compiled with 3.8.4 (TASTy is backward- but not
// forward-compatible, so the reader can't be older), and that compiler's bridge needs JDK 17+
// to even run -- kept separate from Scala3 so it doesn't force every other project's JDK 8/11
// matrix cells to also require JDK 17.
lazy val KyoScala3        = "3.8.4"
lazy val allCrossVersions = Seq(Scala212, Scala213, Scala3)

ThisBuild / organization := "com.bbrownsound"
ThisBuild / scalaVersion := Scala213
ThisBuild / crossScalaVersions := allCrossVersions

Global / onChangedBuildSource := ReloadOnSourceChanges

lazy val core = (project in file("./modules/core"))
  .settings(
    name := "testcontainers-scala-kafka-utils-core",
    (publish / skip) := false,
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    // sbt-scoverage's own default and its hardcoded per-version fallback table don't cover our
    // exact Scala212/Scala213 patch releases, so no scalac-scoverage-plugin build exists for
    // either at that default. 2.5.0 is the newest release confirmed published for both.
    coverageScalacPluginVersion := "2.5.0",
    libraryDependencies ++= (Dependencies.coreDeps ++ Dependencies.testDeps)
  )

lazy val ce = (project in file("./modules/ce"))
  .dependsOn(core)
  .settings(
    name := "testcontainers-scala-kafka-utils-ce",
    (publish / skip) := false,
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    coverageScalacPluginVersion := "2.5.0", // see core's settings above
    libraryDependencies ++= (Dependencies.ceDeps ++ Dependencies.testDeps)
  )

lazy val zio = (project in file("./modules/zio"))
  .dependsOn(core, ce)
  .settings(
    name := "testcontainers-scala-kafka-utils-zio",
    (publish / skip) := false,
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    coverageScalacPluginVersion := "2.5.0", // see core's settings above
    libraryDependencies ++= (Dependencies.zioDeps ++ Dependencies.testDeps)
  )

lazy val kyo = (project in file("./modules/kyo"))
  .dependsOn(core, ce)
  .settings(
    name := "testcontainers-scala-kafka-utils-kyo",
    (publish / skip) := false,
    // kyo-core only publishes for Scala 3, and specifically needs KyoScala3 (see its
    // definition above) -- the "kyo" CI job reaches it via `sbt 'set ThisBuild / scalaVersion
    // := "3.8.4"' kyo/...`, not `++3.8.4` (sbt's cross-build command needs the version listed
    // in crossScalaVersions, or it silently falls back; `set` assigns scalaVersion directly,
    // sidestepping that). That reaches core and ce too (which kyo depends on), so both get
    // rebuilt fresh under 3.8.4 within that isolated invocation; the main build matrix's
    // separate job runs (Scala3 = 3.3.9) are unaffected.
    crossScalaVersions := Seq(KyoScala3),
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    libraryDependencies ++= (Dependencies.kyoDeps ++ Dependencies.testDeps)
  )

lazy val root = project
  .in(file("."))
  .settings(
    name := "testcontainers-scala-kafka-utils",
    (publish / skip) := true,
    coverageScalacPluginVersion := "2.5.0" // see core's settings above
  )
  .aggregate(core, ce, zio)

inThisBuild(
  List(
    organization := "com.bbrownsound",
    description := "Kafka test helpers for testcontainers-scala: produce and consume against a real, containerized broker, with synchronous (core), cats-effect (ce), ZIO, and Kyo variants.",
    homepage := Some(url("https://github.com/brbrown25/testcontainers-scala-kafka-utils")),
    licenses := List("MIT" -> url("https://github.com/brbrown25/testcontainers-scala-kafka-utils/blob/main/LICENSE")),
    developers := List(
      Developer(
        "brbrown25",
        "Brandon Brown",
        "brandon@bbrownsound.com",
        url("https://bbrownsound.com")
      )
    ),
    semanticdbEnabled := true, // enable SemanticDB
    semanticdbVersion := "4.13.9", // scalafixSemanticdb.revision (4.6.0) predates Scala 2.13.18
    scalafixScalaBinaryVersion := CrossVersion.binaryScalaVersion(scalaVersion.value),
    scalafixDependencies += "com.github.liancheng" %% "organize-imports" % "0.6.0",
    scalacOptions ++= Seq("-Wconf:origin=scala.collection.compat.*:s", "-Ywarn-unused")
  )
)

addCommandAlias("fix", "scalafixAll")
addCommandAlias("fixCheck", "scalafixAll --check")
addCommandAlias("fmt", "scalafmtSbt; scalafmtAll")
addCommandAlias("fmtCheck", "scalafmtSbtCheck; scalafmtCheckAll")
addCommandAlias("prepare", "fix; fmt")
addCommandAlias("checkAll", "fixCheck; fmtCheck")
