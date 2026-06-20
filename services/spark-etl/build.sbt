ThisBuild / scalaVersion := "2.12.18"
ThisBuild / version := "1.0.0"

lazy val sparkVersion = "3.5.1"

lazy val root = (project in file("."))
  .settings(
    name := "spark-etl",
    libraryDependencies ++= Seq(
      "org.apache.spark" %% "spark-sql" % sparkVersion % Provided,
      "org.apache.spark" %% "spark-sql-kafka-0-10" % sparkVersion,
      "com.clickhouse" % "clickhouse-jdbc" % "0.6.0-patch5"
    ),
    assembly / assemblyMergeStrategy := {
      case PathList("META-INF", xs @ _*) if xs.nonEmpty && xs.last.endsWith(".SF") => MergeStrategy.discard
      case PathList("META-INF", xs @ _*) if xs.nonEmpty && xs.last.endsWith(".DSA") => MergeStrategy.discard
      case PathList("META-INF", xs @ _*) if xs.nonEmpty && xs.last.endsWith(".RSA") => MergeStrategy.discard
      case "module-info.class" => MergeStrategy.discard
      case x =>
        val oldStrategy = (assembly / assemblyMergeStrategy).value
        oldStrategy(x)
    },
    assembly / mainClass := Some("com.logpipeline.etl.LogMetricsEtlJob")
  )
