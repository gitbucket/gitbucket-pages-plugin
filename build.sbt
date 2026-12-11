organization := "gitbucket"
name := "gitbucket-pages-plugin"
scalaVersion := "2.13.18"
version := "1.12.0"
gitbucketVersion := "4.49.0"
scalacOptions := Seq("-unchecked", "-deprecation", "-encoding", "utf8", "-feature")

libraryDependencies += "org.scalatra" %% "scalatra-scalatest-javax" % "3.2.1" % Test

scalafmtOnCompile := true

// Tests use their own GitBucket home (repositories, H2 database) under target/
Test / fork := true
Test / javaOptions += s"-Dgitbucket.home=${(target.value / "test-gitbucket-home").getAbsolutePath}"
