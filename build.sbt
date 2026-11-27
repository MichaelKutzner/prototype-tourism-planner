val scala3 = "3.10.1"

ThisBuild / scalaVersion := scala3

lazy val core = (projectMatrix in file("core"))
  .settings(
    name := "core",
  )
  .jvmPlatform(scalaVersions = Seq(scala3))
  .jsPlatform(
    scalaVersions = Seq(scala3),
    settings = Seq(scalaJSUseMainModuleInitializer := true),
  )
  // .nativePlatform(scalaVersions = Seq(scala3))

lazy val runJvm = inputKey[Unit]("Run JVM code")
lazy val runJs = inputKey[Unit]("Run JavaScript code")

lazy val root = rootProject.autoAggregate
  .settings(
    publish / skip := true,
    runJvm := (core.jvm(scalaVersion = scala3) / Compile / run).evaluated,
    runJs := (core.js(scalaVersion = scala3) / Compile / run).evaluated,
  )
