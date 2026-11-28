val scala3 = "3.10.1"

ThisBuild / scalaVersion := scala3

lazy val core = (projectMatrix in file("core"))
  .settings(
    name := "core",
    // allowMismatchScala := true,
  )
  .dependsOn(motisClient)
  .jvmPlatform(
    scalaVersions = Seq(scala3),
    settings = Seq(
      Compile / unmanagedSourceDirectories += (LocalRootProject / baseDirectory).value / "core" / "jvm" / "src" / "main" / "scala",
    ),
  )
  .jsPlatform(
    scalaVersions = Seq(scala3),
    settings = Seq(
      // Sources
      Compile / unmanagedSourceDirectories += (LocalRootProject / baseDirectory).value / "core" / "js" / "src" / "main" / "scala",
      libraryDependencies += "org.scala-js" %% "scalajs-dom" % "2.8.1",
      // Build options
      scalaJSUseMainModuleInitializer := true,
      // Warning: Scala.js will assume, that it owns this directory. Therefore all other files will be deleted during build.
      Compile / fastLinkJS / scalaJSLinkerOutputDirectory := (LocalRootProject / baseDirectory).value / "web" / "js",
    ),
  )

lazy val motisClient = project
  .in(file("./motis-client/"))
  .settings(
    name := "motis-client",
    scalaVersion := scala3,
    libraryDependencies ++= Seq(
      // Copied from generated OpenAPI client
      "com.softwaremill.sttp.client4" %% "core" % "4.0.15",
      "com.softwaremill.sttp.client4" %% "circe" % "4.0.15",
      "io.circe" %% "circe-generic" % "0.14.15",
    ),
  )
  .enablePlugins(ScalaJSPlugin)

lazy val runJvm = inputKey[Unit]("Run JVM code")
lazy val runJs = inputKey[Unit]("Run JavaScript code")
lazy val buildWeb = taskKey[Unit]("Build JavaScript code")

lazy val root = rootProject.autoAggregate
  .settings(
    publish / skip := true,
    runJvm := (core.jvm(scalaVersion = scala3) / Compile / run).evaluated,
    runJs := (core.js(scalaVersion = scala3) / Compile / run).evaluated,
    buildWeb := Def.uncached {
      val _ = (core.js(scalaVersion = scala3) / Compile / fastLinkJS).value
      ()
    },
  )
