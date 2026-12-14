lazy val Scala212         = "2.12.17"
lazy val Scala213         = "2.13.18"
lazy val Scala3           = "3.3.9"
lazy val allCrossVersions = Seq(Scala212, Scala213, Scala3)

ThisBuild / organization := "com.bbrownsound"
ThisBuild / scalaVersion := Scala213
ThisBuild / crossScalaVersions := allCrossVersions

Global / onChangedBuildSource := ReloadOnSourceChanges

def adopt(version: String): JavaSpec = JavaSpec(JavaSpec.Distribution.Adopt, version)

ThisBuild / githubWorkflowJavaVersions := Seq(adopt("8"), adopt("11"), adopt("17"))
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
  )
)
ThisBuild / githubWorkflowPublishTargetBranches :=
  Seq(
    RefPredicate.StartsWith(Ref.Tag("v")),
    RefPredicate.Contains(Ref.Branch("master")),
    RefPredicate.Contains(Ref.Branch("main"))
  )

ThisBuild / githubWorkflowPublish := Seq(
  WorkflowStep.Sbt(
    List("ci-release"),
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
