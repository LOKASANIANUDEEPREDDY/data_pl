package com.logpipeline.etl

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.streaming.Trigger
import org.apache.spark.sql.types._

object LogMetricsEtlJob {

  private val EventSchema = StructType(Seq(
    StructField("event_id", StringType),
    StructField("timestamp", StringType),
    StructField("service", StringType),
    StructField("level", StringType),
    StructField("message", StringType),
    StructField("trace_id", StringType),
    StructField("method", StringType),
    StructField("path", StringType),
    StructField("status_code", IntegerType),
    StructField("latency_ms", IntegerType),
    StructField("host", StringType)
  ))

  def main(args: Array[String]): Unit = {
    val kafkaBootstrap = sys.env.getOrElse("KAFKA_BOOTSTRAP", "localhost:9092")
    val kafkaTopic = sys.env.getOrElse("KAFKA_TOPIC", "raw.logs")
    val clickhouseUrl = sys.env.getOrElse("CLICKHOUSE_JDBC_URL", "jdbc:clickhouse://localhost:8123/logs")
    val clickhouseUser = sys.env.getOrElse("CLICKHOUSE_USER", "default")
    val clickhousePassword = sys.env.getOrElse("CLICKHOUSE_PASSWORD", "")

    val spark = SparkSession.builder()
      .appName("log-metrics-etl")
      .config("spark.sql.session.timeZone", "UTC")
      .getOrCreate()

    import spark.implicits._

    val rawKafka = spark.readStream
      .format("kafka")
      .option("kafka.bootstrap.servers", kafkaBootstrap)
      .option("subscribe", kafkaTopic)
      .option("startingOffsets", "latest")
      .option("failOnDataLoss", "false")
      .load()

    val parsed = rawKafka
      .select(from_json(col("value").cast("string"), EventSchema).as("event"))
      .select("event.*")
      .withColumn("timestamp", to_timestamp(col("timestamp")))
      .filter(col("event_id").isNotNull && col("service").isNotNull)

    val rawWriter = parsed.writeStream
      .foreachBatch { (batch: DataFrame, _: Long) =>
        if (!batch.isEmpty) {
          writeJdbc(batch, clickhouseUrl, clickhouseUser, clickhousePassword, "raw_logs")
        }
      }
      .outputMode("append")
      .trigger(Trigger.ProcessingTime("10 seconds"))
      .option("checkpointLocation", "/tmp/checkpoints/raw_logs")
      .start()

    val metrics = parsed
      .withWatermark("timestamp", "2 minutes")
      .groupBy(
        window(col("timestamp"), "1 minute"),
        col("service")
      )
      .agg(
        count(lit(1)).as("request_count"),
        sum(when(col("level") === "ERROR", 1).otherwise(0)).as("error_count"),
        expr("percentile_approx(latency_ms, 0.5)").as("p50_latency"),
        expr("percentile_approx(latency_ms, 0.95)").as("p95_latency"),
        expr("percentile_approx(latency_ms, 0.99)").as("p99_latency")
      )
      .select(
        col("service"),
        col("window.start").as("window_start"),
        col("request_count"),
        col("error_count"),
        col("p50_latency"),
        col("p95_latency"),
        col("p99_latency")
      )

    val metricsWriter = metrics.writeStream
      .foreachBatch { (batch: DataFrame, _: Long) =>
        if (!batch.isEmpty) {
          writeJdbc(batch, clickhouseUrl, clickhouseUser, clickhousePassword, "metrics_1m")
        }
      }
      .outputMode("append")
      .trigger(Trigger.ProcessingTime("10 seconds"))
      .option("checkpointLocation", "/tmp/checkpoints/metrics_1m")
      .start()

    rawWriter.awaitTermination()
    metricsWriter.awaitTermination()
  }

  private def writeJdbc(
      batch: DataFrame,
      url: String,
      user: String,
      password: String,
      table: String
  ): Unit = {
    batch.write
      .format("jdbc")
      .option("url", url)
      .option("dbtable", table)
      .option("user", user)
      .option("password", password)
      .option("driver", "com.clickhouse.jdbc.ClickHouseDriver")
      .mode("append")
      .save()
  }
}
