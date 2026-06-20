FROM sbtscala/scala-sbt:eclipse-temurin-17.0.11_9_1.10.1_2.12.18 AS build
WORKDIR /app
COPY services/spark-etl/build.sbt .
COPY services/spark-etl/project ./project
COPY services/spark-etl/src ./src
RUN sbt -Dsbt.log.noformat=true clean assembly

FROM apache/spark:3.5.1-java17
USER root
RUN apt-get update && apt-get install -y --no-install-recommends netcat-openbsd \
    && rm -rf /var/lib/apt/lists/*
COPY --from=build /app/target/scala-2.12/spark-etl-assembly-1.0.0.jar /opt/spark/jars/log-metrics-etl.jar
COPY docker/spark/entrypoint.sh /opt/spark/entrypoint.sh
RUN chmod +x /opt/spark/entrypoint.sh
USER spark
ENTRYPOINT ["/opt/spark/entrypoint.sh"]
