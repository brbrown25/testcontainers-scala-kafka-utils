ThisBuild / libraryDependencySchemes ++= Seq(
  "org.scala-lang.modules" %% "scala-xml" % VersionScheme.Always
)

addSbtPlugin("ch.epfl.scala"      % "sbt-scalafix"       % "0.14.10")
addSbtPlugin("com.github.sbt"     % "sbt-unidoc"         % "0.5.0")
addSbtPlugin("com.typesafe"       % "sbt-mima-plugin"    % "1.1.1")
addSbtPlugin("pl.project13.scala" % "sbt-jmh"            % "0.4.4")
addSbtPlugin("org.scalameta"      % "sbt-mdoc"           % "2.3.7")
addSbtPlugin("org.scalameta"      % "sbt-scalafmt"       % "2.5.0")
addSbtPlugin("com.eed3si9n"       % "sbt-buildinfo"      % "0.11.0")
addSbtPlugin("com.github.sbt"     % "sbt-github-actions" % "0.20.0")
addSbtPlugin("org.scoverage" % "sbt-scoverage" % "2.4.5") // 2.0.6 has no scalac-scoverage-plugin build for 2.13.18
// https://github.com/olafurpg/sbt-ci-release
addSbtPlugin("com.github.sbt" % "sbt-ci-release" % "1.12.1")
