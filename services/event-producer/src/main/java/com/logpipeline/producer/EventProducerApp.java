package com.logpipeline.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class EventProducerApp {

    private EventProducerApp() {
    }

    public static void main(String[] args) throws Exception {
        String bootstrap = env("KAFKA_BOOTSTRAP", "localhost:9092");
        String topic = env("KAFKA_TOPIC", "raw.logs");
        int eventsPerSec = Integer.parseInt(env("EVENTS_PER_SEC", "5"));
        long maxEvents = Long.parseLong(env("MAX_EVENTS", "0"));

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        LogEventGenerator generator = new LogEventGenerator();

        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.LINGER_MS_CONFIG, "20");

        AtomicLong sent = new AtomicLong();

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
            long intervalMs = Math.max(1, 1000L / eventsPerSec);
            ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

            scheduler.scheduleAtFixedRate(() -> {
                try {
                    LogEvent event = generator.nextEvent();
                    String payload = mapper.writeValueAsString(event);
                    producer.send(new ProducerRecord<>(topic, event.service(), payload));
                    long count = sent.incrementAndGet();
                    if (count % 100 == 0) {
                        System.out.printf("Published %d events to topic %s%n", count, topic);
                    }
                    if (maxEvents > 0 && count >= maxEvents) {
                        System.out.printf("Reached MAX_EVENTS=%d, shutting down.%n", maxEvents);
                        scheduler.shutdown();
                    }
                } catch (Exception e) {
                    System.err.printf("Failed to publish event: %s%n", e.getMessage());
                }
            }, 0, intervalMs, TimeUnit.MILLISECONDS);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                scheduler.shutdown();
                try {
                    scheduler.awaitTermination(5, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                producer.flush();
            }));

            if (maxEvents > 0) {
                scheduler.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
            } else {
                Thread.currentThread().join();
            }
        }
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
