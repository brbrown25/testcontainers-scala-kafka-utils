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

def adopt(version: String): JavaSpec = JavaSpec(JavaSpec.Distribution.Adopt, version)

// JDK 8 (2014) is past its practical support horizon, and this project's own newer modules
// already require 11 (zio) / 17 (kyo, formatting) to even load their dependencies' classfiles --
// it was already the outlier, not the baseline. Two JDKs (oldest realistically supported,
// current default LTS) bracket what users would actually run, mirroring the same choice in
// flink-proto-confluent's CI (#36).
ThisBuild / githubWorkflowJavaVersions := Seq(adopt("11"), adopt("17"))
ThisBuild / githubWorkflowJobSetup ++= Seq(
  WorkflowStep.Use(UseRef.Public("sbt", "setup-sbt", "v1"), name = Some("Setup sbt"))
)
ThisBuild / githubWorkflowArtifactUpload := false
ThisBuild / githubWorkflowBuild := Seq(
  // Works around testcontainers/testcontainers-java#11212: Docker raised its minimum accepted
  // API version, and this project's 2022-era testcontainers dependency defaults to an old one.
  WorkflowStep.Run(
    List("echo 'api.version=1.44' > ~/.docker-java.properties"),
    name = Some("Work around Docker's raised minimum API version (testcontainers-java#11212)")
  ),
  WorkflowStep.Sbt(
    List("coverage", "core/test", "core/coverageAggregate"),
    name = Some("Build project")
  ),
  WorkflowStep.Use(
    UseRef.Public("codecov", "codecov-action", "v4"),
    name = Some("Upload coverage to Codecov"),
    params = Map("token" -> "${{ secrets.CODECOV_TOKEN }}")
  )
)
// zio's own classfiles need JDK 17 to even load (confirmed empirically: a JDK 11 run throws
// UnsupportedClassVersionError loading zio.internal.MutableQueueFieldsPadding, class file
// version 61 -- zio ships some classes at a newer bytecode target than others), so it's not
// part of the regular 8/11/17 matrix above (which only tests `core` now, see githubWorkflowBuild)
// -- it gets its own job here, pinned to JDK 17, across the same Scala cross-versions as core.
ThisBuild / githubWorkflowAddedJobs ++= Seq(
  WorkflowJob(
    "zio",
    "Build and Test (ZIO)",
    githubWorkflowJobSetup.value.toList ::: List(
      WorkflowStep.Run(
        List("echo 'api.version=1.44' > ~/.docker-java.properties"),
        name = Some("Work around Docker's raised minimum API version (testcontainers-java#11212)")
      ),
      WorkflowStep.Run(
        List("sbt '++ ${{ matrix.scala }}' coverage zio/test zio/coverageAggregate"),
        name = Some("Build project")
      ),
      WorkflowStep.Use(
        UseRef.Public("codecov", "codecov-action", "v4"),
        name = Some("Upload coverage to Codecov"),
        params = Map("token" -> "${{ secrets.CODECOV_TOKEN }}")
      )
    ),
    scalas = allCrossVersions.toList,
    javas = List(adopt("17"))
  ),
  WorkflowJob(
    "formatting",
    "Check formatting",
    githubWorkflowJobSetup.value.toList ::: List(
      // do to some quirks with scalafix and scala3 use scala 2.13 for the formatting
      WorkflowStep
        .Run(List(s"sbt ++$Scala213 checkAll"), name = Some("Check formatting"))
    ),
    scalas = List(Scala213),
    javas = List(adopt("17")) // zio's classfiles need JDK 17+ to load, see the "zio" job above
  ),
  // kyo-core only publishes for Scala 3 and requires JDK 25+ at runtime (its classfiles target
  // class file version 69), so it can't share root's cross-built matrix (every other project
  // only needs JDK 8/11/17) -- it gets its own job, on its own JDK.
  WorkflowJob(
    "kyo",
    "Build and Test (Kyo)",
    List(
      WorkflowStep.Checkout,
      WorkflowStep.Use(
        UseRef.Public("actions", "setup-java", "v4"),
        name = Some("Setup Java (temurin@25)"),
        params = Map("distribution" -> "temurin", "java-version" -> "25", "cache" -> "sbt")
      ),
      WorkflowStep.Use(UseRef.Public("sbt", "setup-sbt", "v1"), name = Some("Setup sbt")),
      WorkflowStep.Run(
        List("echo 'api.version=1.44' > ~/.docker-java.properties"),
        name = Some("Work around Docker's raised minimum API version (testcontainers-java#11212)")
      ),
      // scalafix's ExplicitResultTypes/RemoveUnused/OrganizeImports.removeUnused rules are
      // Scala-2-only (see the "formatting" job's comment above) -- scalafmt alone is checked here.
      WorkflowStep.Run(List(s"sbt ++$KyoScala3 kyo/scalafmtCheckAll"), name = Some("Check formatting")),
      WorkflowStep.Run(
        List(s"sbt ++$KyoScala3 coverage kyo/test kyo/coverageAggregate"),
        name = Some("Build project")
      ),
      WorkflowStep.Use(
        UseRef.Public("codecov", "codecov-action", "v4"),
        name = Some("Upload coverage to Codecov"),
        params = Map("token" -> "${{ secrets.CODECOV_TOKEN }}")
      )
    ),
    scalas = List(KyoScala3),
    javas = List(JavaSpec(JavaSpec.Distribution.Temurin, "25"))
  )
)
ThisBuild / githubWorkflowPublishTargetBranches :=
  Seq(
    RefPredicate.StartsWith(Ref.Tag("v")),
    RefPredicate.Contains(Ref.Branch("master")),
    RefPredicate.Contains(Ref.Branch("main"))
  )

// Central Portal's publish endpoint intermittently 429s GitHub Actions' shared egress IP range
// (not a credentials or volume problem -- confirmed separately: no 401/403 ever, and the same
// request succeeds immediately from a non-GH-Actions IP). Retrying a few times with a real
// delay between attempts rides out the rate-limit window instead of failing the whole publish
// on the first hit.
ThisBuild / githubWorkflowPublish := Seq(
  WorkflowStep.Use(
    UseRef.Public("nick-fields", "retry", "v3"),
    name = Some("Run sbt ci-release"),
    params = Map(
      "timeout_minutes"    -> "10",
      "max_attempts"       -> "3",
      "retry_wait_seconds" -> "90",
      "command"            -> "sbt ci-release"
    ),
    env = Map(
      "PGP_PASSPHRASE"    -> "${{ secrets.PGP_PASSPHRASE }}",
      "PGP_SECRET"        -> "${{ secrets.PGP_SECRET }}",
      "SONATYPE_PASSWORD" -> "${{ secrets.SONATYPE_PASSWORD }}",
      "SONATYPE_USERNAME" -> "${{ secrets.SONATYPE_USERNAME }}"
    )
  )
)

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
    // Adds KyoScala3 on top of the regular matrix's allCrossVersions (not the other way
    // around) so `sbt ++3.8.4 kyo/...` (the "kyo" CI job, and kyo's own crossScalaVersions
    // below) cross-builds core under exactly the Scala version kyo needs, instead of silently
    // falling back to the default Scala3 (whose older compiler can't even read JDK 25's
    // classfiles, which the kyo job's JDK is pinned to). This doesn't touch the regular build
    // matrix: that's driven by `ThisBuild / crossScalaVersions` (allCrossVersions) above, a
    // separate, more specific setting of the same key scoped to ThisBuild instead of core.
    crossScalaVersions += KyoScala3,
    libraryDependencies ++= (Dependencies.coreDeps ++ Dependencies.testDeps)
  )

lazy val zio = (project in file("./modules/zio"))
  .dependsOn(core)
  .settings(
    name := "testcontainers-scala-kafka-utils-zio",
    (publish / skip) := false,
    coverageMinimumStmtTotal := 80,
    coverageFailOnMinimum := true,
    coverageScalacPluginVersion := "2.5.0", // see core's settings above
    libraryDependencies ++= (Dependencies.zioDeps ++ Dependencies.testDeps)
  )

lazy val kyo = (project in file("./modules/kyo"))
  .dependsOn(core)
  .settings(
    name := "testcontainers-scala-kafka-utils-kyo",
    (publish / skip) := false,
    // kyo-core only publishes for Scala 3, and specifically needs KyoScala3 (see its
    // definition above) -- invoke with `sbt ++3.8.4 kyo/...`, same as the "kyo" custom CI job.
    // `++` sets scalaVersion for the whole session (including core, which kyo depends on), so
    // core gets rebuilt fresh under 3.8.4 within that isolated invocation; the main build
    // matrix's separate job runs (Scala3 = 3.3.9) are unaffected.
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
  .aggregate(core, zio)

inThisBuild(
  List(
    organization := "com.bbrownsound",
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
addCommandAlias("prepare", "fix; fmt; githubWorkflowGenerate")
addCommandAlias("checkAll", "fixCheck; fmtCheck; githubWorkflowCheck")
