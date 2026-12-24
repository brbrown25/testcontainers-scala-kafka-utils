lazy val Scala212 = "2.12.21"
lazy val Scala213 = "2.13.18"
lazy val Scala3   = "3.9.0"
// kyo-core/kyo-cats 1.0.0-RC5 were compiled with 3.8.4 (TASTy is backward- but not
// forward-compatible, so the reader can't be older), and that compiler's bridge needs JDK 17+
// to even run -- kept separate from Scala3 so the rest of the build doesn't move to the newer compiler.
lazy val KyoScala3        = "3.8.4"
lazy val allCrossVersions = Seq(Scala212, Scala213, Scala3)

ThisBuild / organization := "com.bbrownsound"
ThisBuild / scalaVersion := Scala213
ThisBuild / crossScalaVersions := allCrossVersions
ThisBuild / versionScheme := Some("early-semver")

// The release each published module is checked against for binary compatibility. Bump after
// every release.
lazy val mimaSettings = Seq(
  mimaPreviousArtifacts := Set(organization.value %% moduleName.value % "0.1.0")
)

Global / onChangedBuildSource := ReloadOnSourceChanges

lazy val core = (project in file("./modules/core"))
  .settings(
    mimaSettings,
    name := "testcontainers-scala-kafka-utils-core",
    (publish / skip) := false,
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    // sbt-scoverage's own default and its hardcoded per-version fallback table don't cover our
    // exact Scala212/Scala213 patch releases, so no scalac-scoverage-plugin build exists for
    // either at that default. 2.5.2 is published for both (2.5.0 has no 2.12.21 build).
    coverageScalacPluginVersion := "2.5.2",
    libraryDependencies ++= (Dependencies.coreDeps ++ Dependencies.testDeps)
  )

lazy val ce = (project in file("./modules/ce"))
  .dependsOn(core)
  .settings(
    mimaSettings,
    name := "testcontainers-scala-kafka-utils-ce",
    (publish / skip) := false,
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    coverageScalacPluginVersion := "2.5.2", // see core's settings above
    libraryDependencies ++= (Dependencies.ceDeps ++ Dependencies.testDeps)
  )

lazy val zio = (project in file("./modules/zio"))
  .dependsOn(core, ce)
  .settings(
    mimaSettings,
    name := "testcontainers-scala-kafka-utils-zio",
    (publish / skip) := false,
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    coverageScalacPluginVersion := "2.5.2", // see core's settings above
    libraryDependencies ++= (Dependencies.zioDeps ++ Dependencies.testDeps)
  )

lazy val kyo = (project in file("./modules/kyo"))
  .dependsOn(core, ce)
  .settings(
    mimaSettings,
    name := "testcontainers-scala-kafka-utils-kyo",
    (publish / skip) := false,
    // kyo-core only publishes for Scala 3, and specifically needs KyoScala3 (see its
    // definition above) -- the "kyo" CI job reaches it via `sbt 'set ThisBuild / scalaVersion
    // := "3.8.4"' kyo/...`, not `++3.8.4` (sbt's cross-build command needs the version listed
    // in crossScalaVersions, or it silently falls back; `set` assigns scalaVersion directly,
    // sidestepping that). That reaches core and ce too (which kyo depends on), so both get
    // rebuilt fresh under 3.8.4 within that isolated invocation; the main build matrix's
    // separate job runs (Scala3 = 3.9.0) are unaffected.
    crossScalaVersions := Seq(KyoScala3),
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    libraryDependencies ++= (Dependencies.kyoDeps ++ Dependencies.testDeps)
  )

// Compiler- and container-checked getting-started pages for core/ce/zio: depends on all three
// so mdoc's code fences actually run against a real Kafka container, the same way a test would.
// kyo is deliberately excluded (see docsKyo below) -- it can't share a classpath with these at
// any one scalaVersion.
lazy val docs = (project in file("modules/docs"))
  .dependsOn(core, ce, zio)
  .enablePlugins(MdocPlugin)
  .settings(
    name := "testcontainers-scala-kafka-utils-docs",
    (publish / skip) := true,
    mdocIn := (ThisBuild / baseDirectory).value / "docs" / "content",
    mdocOut := (ThisBuild / baseDirectory).value / "website" / "docs",
    libraryDependencies ++= Dependencies.docsDeps
  )

// kyo's own getting-started page, isolated the same way its CI test/publish jobs already are --
// `set ThisBuild / scalaVersion := "3.8.4"` before `docsKyo/mdoc`, not `++3.8.4` (see kyo's own
// settings above for why). Output lands under website/docs/kyo so it's still reachable from the
// main docs site's navigation.
lazy val docsKyo = (project in file("modules/docs-kyo"))
  .dependsOn(kyo)
  .enablePlugins(MdocPlugin)
  .settings(
    name := "testcontainers-scala-kafka-utils-docs-kyo",
    (publish / skip) := true,
    crossScalaVersions := Seq(KyoScala3),
    mdocIn := (ThisBuild / baseDirectory).value / "docs" / "kyo",
    mdocOut := (ThisBuild / baseDirectory).value / "website" / "docs" / "kyo",
    libraryDependencies ++= Dependencies.docsDeps
  )

lazy val root = project
  .in(file("."))
  .enablePlugins(ScalaUnidocPlugin)
  .settings(
    name := "testcontainers-scala-kafka-utils",
    (publish / skip) := true,
    mimaFailOnNoPrevious := false, // nothing published from root
    coverageScalacPluginVersion := "2.5.2", // see core's settings above
    // Single aggregated Scaladoc tree for core/ce/zio -- kyo can't join this (see docsKyo's own
    // comment above): `sbt unidoc` runs at the default scalaVersion, which kyo doesn't cross-build
    // against. kyo gets its own `sbt 'set ThisBuild / scalaVersion := "3.8.4"' kyo/doc` instead,
    // published alongside this one but as a separate tree (see docs.yml).
    ScalaUnidoc / unidoc / unidocProjectFilter := inProjects(core, ce, zio)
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
