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
      // `set ThisBuild / scalaVersion` (not `++3.8.4`) because `++` falls back to a project's
      // listed crossScalaVersions when the requested version isn't in it, and core's own
      // crossScalaVersions deliberately doesn't include KyoScala3 (see core's comment) -- `set`
      // assigns scalaVersion directly, compiling core fresh under 3.8.4 without needing it
      // listed there.
      WorkflowStep.Run(
        List(s"""sbt 'set ThisBuild / scalaVersion := "$KyoScala3"' kyo/scalafmtCheckAll"""),
        name = Some("Check formatting")
      ),
      WorkflowStep.Run(
        List(s"""sbt 'set ThisBuild / scalaVersion := "$KyoScala3"' coverage kyo/test kyo/coverageAggregate"""),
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

// kyo isn't aggregated under root (see the "kyo" build job's comment), so the publish job
// above -- whose `ci-release` cross-publishes via `+publish`/`+publishSigned`, which only
// reaches root's aggregated children -- never touches it. Scoped `+kyo/publish` (not unscoped
// `+publish`) cross-builds over *kyo's own* crossScalaVersions (just KyoScala3), not core/zio's,
// so this can't collide with or duplicate their publish. Needs its own JDK (25, same as the
// "kyo" test job) since kyo depends on kyo-core's own classfiles, which need JDK 25 to load even
// just to compile against them.
ThisBuild / githubWorkflowAddedJobs ++= Seq(
  WorkflowJob(
    "publish-kyo",
    "Publish Artifacts (Kyo)",
    List(
      WorkflowStep.Checkout,
      WorkflowStep.Use(
        UseRef.Public("actions", "setup-java", "v4"),
        name = Some("Setup Java (temurin@25)"),
        params = Map("distribution" -> "temurin", "java-version" -> "25", "cache" -> "sbt")
      ),
      WorkflowStep.Use(UseRef.Public("sbt", "setup-sbt", "v1"), name = Some("Setup sbt")),
      WorkflowStep.Use(
        UseRef.Public("nick-fields", "retry", "v3"),
        name = Some("Run sbt ci-release (kyo)"),
        params = Map(
          "timeout_minutes"    -> "10",
          "max_attempts"       -> "3",
          "retry_wait_seconds" -> "90",
          "command"            -> "sbt ci-release"
        ),
        env = Map(
          // Overrides sbt-ci-release's own default commands (+publish / +publishSigned) to
          // scope them to kyo instead of running unscoped at root.
          "CI_SNAPSHOT_RELEASE" -> "+kyo/publish",
          "CI_RELEASE"          -> "+kyo/publishSigned",
          "PGP_PASSPHRASE"      -> "${{ secrets.PGP_PASSPHRASE }}",
          "PGP_SECRET"          -> "${{ secrets.PGP_SECRET }}",
          "SONATYPE_PASSWORD"   -> "${{ secrets.SONATYPE_PASSWORD }}",
          "SONATYPE_USERNAME"   -> "${{ secrets.SONATYPE_USERNAME }}"
        )
      )
    ),
    // Mirrors the auto-generated "publish" job's own `if:`, derived from
    // githubWorkflowPublishTargetBranches -- keep these in sync if that setting ever changes.
    cond = Some(
      "github.event_name != 'pull_request' && (startsWith(github.ref, 'refs/tags/v') || " +
        "(startsWith(github.ref, 'refs/heads/') && contains(github.ref, 'master')) || " +
        "(startsWith(github.ref, 'refs/heads/') && contains(github.ref, 'main')))"
    ),
    needs = List("kyo"),
    scalas = List(KyoScala3),
    javas = List(JavaSpec(JavaSpec.Distribution.Temurin, "25"))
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

lazy val kyo = (project in file("./modules/kyo"))
  .dependsOn(core)
  .settings(
    name := "testcontainers-scala-kafka-utils-kyo",
    (publish / skip) := false,
    // kyo-core only publishes for Scala 3, and specifically needs KyoScala3 (see its
    // definition above) -- the "kyo" CI job reaches it via `sbt 'set ThisBuild / scalaVersion
    // := "3.8.4"' kyo/...`, not `++3.8.4` (sbt's cross-build command needs the version listed
    // in crossScalaVersions, or it silently falls back; `set` assigns scalaVersion directly,
    // sidestepping that). That reaches core too (which kyo depends on), so core gets rebuilt
    // fresh under 3.8.4 within that isolated invocation; the main build matrix's separate job
    // runs (Scala3 = 3.3.9) are unaffected.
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
