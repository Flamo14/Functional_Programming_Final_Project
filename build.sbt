// Build configuration for the Functional E-Commerce Sales Data Processing Application
ThisBuild / version := "0.1.0-SNAPSHOT"
ThisBuild / scalaVersion := "3.3.4"
ThisBuild / organization := "lv.tsi.fp"

lazy val root = (project in file("."))
  .settings(
    name := "ecommerce-sales-fp-processor",
    description := "Functional Data Processing Application for E-Commerce Sales CSV Analytics",
    scalacOptions ++= Seq(
      "-deprecation",
      "-feature",
      "-unchecked",
      "-Xfatal-warnings"
    ),
    libraryDependencies ++= Seq(
      // MUnit for pure functional unit testing
      "org.scalameta" %% "munit" % "1.0.0" % Test
    )
  )
