# Analytic Service - Complete Technical Understanding Guide

## 📚 Table of Contents
1. [Overview](#overview)
2. [Folder Structure](#folder-structure)
3. [Kafka Consumer Implementation](#kafka-consumer-implementation)
4. [@KafkaListener Annotation](#kafkalistener-annotation)
5. [Consumer Groups](#consumer-groups)
6. [Deserialization](#deserialization)
7. [Event Processing](#event-processing)
8. [Consumer vs Producer Comparison](#consumer-vs-producer-comparison)
9. [Error Handling in Consumers](#error-handling-in-consumers)
10. [Complete Event Flow](#complete-event-flow)

---

## 🎯 Overview

**Analytic Service** is a microservice that consumes events from Kafka for analytics processing. It:
- Listens to the `patient` Kafka topic
- Consumes events published by Patient Service
- Deserializes Protocol Buffer messages
- Processes events for analytics (currently just logs)
- Runs on port **4002**
- Acts as a **Kafka Consumer** (opposite of Producer)

**Key Difference from Previous Services:**
- **Patient Service**: Has Kafka **PRODUCER** (publishes events)
- **Auth Service**: No Kafka integration
- **Billing Service**: No Kafka integration
- **Analytic Service**: Has Kafka **CONSUMER** (receives events)

---

## 📁 Folder Structure

```
analytic-service/
├── src/
│   ├── main/
│   │   ├── java/com/pm/analyticservice/
│   │   │   ├── AnalyticServiceApplication.java    # Main entry point
│   │   │   └── kafka/
│   │   │       └── KafkaConsumer.java             # ⭐ Kafka CONSUMER implementation
│   │   ├── proto/
│   │   │   └── patient_event.proto                # Same proto as patient-service
│   │   └── resources/
│   │       └── application.properties             # Kafka consumer configuration
│   └── test/
├── Dockerfile                                      # Container definition
└── pom.xml                                         # Kafka consumer dependencies
```

**Key Observation:**
- Very simple structure - only ONE Java class for business logic
- No database, no REST controllers, no gRPC
- Focus is purely on consuming Kafka events

---

## 📥 Kafka Consumer Implementation

### What is a Kafka Consumer?

A **Kafka Consumer** is a service that:
- **Subscribes** to one or more Kafka topics
- **Polls** for new messages from the topic
- **Processes** the messages
- **Commits** offsets to track progress
- Runs continuously in the background

**Real-World Analogy:**
- **Kafka Producer** = Newspaper publisher (publishes news)
- **Kafka Topic** = Newspaper delivery box
- **Kafka Consumer** = Subscriber reading the newspaper
- **Consumer Group** = Multiple family members sharing one subscription

### Patient Service (Producer) vs Analytic Service (Consumer)

| Aspect | Patient Service (PRODUCER) | Analytic Service (CONSUMER) |
|--------|----------------------------|------------------------------|
| **Role** | Publishes events | Receives events |
| **Class** | `KafkaProducer` | `KafkaConsumer` |
| **Annotation** | `@Service` | `@Service` + `@KafkaListener` |
| **Method** | `sendEvent()` - called manually | `consumeEvent()` - called automatically |
| **Uses** | `KafkaTemplate<K,V>` | Method parameter (byte[]) |
| **Configuration** | Producer config (serializers) | Consumer config (deserializers) |
| **Trigger** | Explicit call from code | Automatic when message arrives |
| **Direction** | Sends TO Kafka | Receives FROM Kafka |

---

## 🎧 @KafkaListener Annotation

### What is @KafkaListener?

`@KafkaListener` is a **Spring Kafka annotation** that marks a method as a Kafka message listener. It:
- Automatically subscribes to specified topics
- Polls Kafka for new messages
- Invokes the annotated method when messages arrive
- Handles deserialization automatically
- Manages consumer lifecycle

### How It Works

```java
@Service
public class KafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumer.class);

    @KafkaListener(topics = "patient", groupId = "analytics-service")  // ⭐ The magic annotation
    public void consumeEvent(byte[] event) {
        try {
            PatientEvent patientEvent = PatientEvent.parseFrom(event);
            log.info("Event received: [PatientId: {}, Name: {}, Email: {}, Event Type: {}]",
                patientEvent.getPatientId(),
                patientEvent.getName(),
                patientEvent.getEmail(),
                patientEvent.getEventType());
        } catch (InvalidProtocolBufferException e) {
            log.error("Error parsing event: {}", e.getMessage());
        }
    }
}
```

**What happens behind the scenes:**
1. Spring Boot scans for `@KafkaListener` annotations at startup
2. Creates a Kafka consumer instance
3. Subscribes to the `patient` topic
4. Starts polling for messages in a background thread
5. When a message arrives, calls `consumeEvent()` with the message data
6. Automatically commits offset after successful processing

### @KafkaListener Parameters

| Parameter | Type | Purpose | Example |
|-----------|------|---------|---------|
| `topics` | String or String[] | Topic(s) to subscribe to | `"patient"` or `{"patient", "orders"}` |
| `groupId` | String | Consumer group ID | `"analytics-service"` |
| `containerFactory` | String | Custom listener container | `"kafkaListenerContainerFactory"` |
| `autoStartup` | boolean | Start automatically | `true` (default) |
| `concurrency` | String | Number of concurrent consumers | `"3"` |

### Comparison with Other Annotations

| Annotation | Purpose | Trigger | Used In |
|------------|---------|---------|---------|
| `@RestController` | HTTP endpoints | HTTP request | Auth, Patient services |
| `@GrpcService` | gRPC endpoints | gRPC call | Billing service |
| `@Scheduled` | Scheduled tasks | Time-based | Background jobs |
| `@KafkaListener` | **Kafka messages** | **Message arrival** | **Analytic service** |

**Key Point:** `@KafkaListener` is event-driven - it reacts to messages, not requests.

---

## 👥 Consumer Groups

### What is a Consumer Group?

A **Consumer Group** is a set of consumers that work together to consume messages from a topic. Key concepts:
- Each consumer in a group gets a unique subset of partitions
- Messages are load-balanced across consumers in the same group
- Each message is delivered to only ONE consumer in the group
- Different groups receive ALL messages independently

### Visual Representation

```
Kafka Topic: "patient" (3 partitions)
┌─────────────┬─────────────┬─────────────┐
│ Partition 0 │ Partition 1 │ Partition 2 │
│ [msg1]      │ [msg2]      │ [msg3]      │
│ [msg4]      │ [msg5]      │ [msg6]      │
└─────────────┴─────────────┴─────────────┘
       │             │             │
       └─────────────┼─────────────┘
                     │
        ┌────────────┴────────────┐
        │                         │
┌───────▼────────┐      ┌─────────▼────────┐
│ Consumer Group │      │ Consumer Group   │
│ "analytics"    │      │ "notification"   │
│                │      │                  │
│ Consumer 1 ────┼──→ Partition 0         │
│ Consumer 2 ────┼──→ Partition 1         │
│ Consumer 3 ────┼──→ Partition 2         │
└────────────────┘      └──────────────────┘
```

**Key Points:**
- Each partition is assigned to ONE consumer in the group
- If you have 3 partitions and 3 consumers, each gets 1 partition
- If you have 3 partitions and 1 consumer, that consumer gets all 3
- If you have 3 partitions and 5 consumers, 2 consumers will be idle

### Our Configuration

```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
```

**What this means:**
- **Topic**: `patient` - subscribes to patient events
- **Group ID**: `analytics-service` - identifies this consumer group
- **Behavior**: Only ONE instance of analytic-service will process each message

### Multiple Consumer Groups Example

```
Patient Service publishes event
        ↓
Kafka Topic: "patient"
        ↓
        ├──→ Consumer Group "analytics-service" (Analytic Service)
        │    └──→ Logs event for analytics
        │
        ├──→ Consumer Group "notification-service" (Notification Service)
        │    └──→ Sends email notification
        │
        └──→ Consumer Group "audit-service" (Audit Service)
             └──→ Stores event in audit log
```

**Each group receives the SAME message independently!**

### Why Use Consumer Groups?

| Benefit | Explanation |
|---------|-------------|
| **Scalability** | Add more consumers to process messages faster |
| **Load Balancing** | Kafka distributes partitions across consumers |
| **Fault Tolerance** | If one consumer dies, others take over its partitions |
| **Independent Processing** | Different groups can process same events differently |
| **Parallel Processing** | Multiple consumers process different partitions simultaneously |

### Consumer Group Rebalancing

**What happens when a consumer joins or leaves?**

```
Initial State (2 consumers, 3 partitions):
Consumer 1: Partition 0, 1
Consumer 2: Partition 2

Consumer 3 joins:
┌─ Rebalancing ─┐
Consumer 1: Partition 0
Consumer 2: Partition 1
Consumer 3: Partition 2

Consumer 2 crashes:
┌─ Rebalancing ─┐
Consumer 1: Partition 0, 1
Consumer 3: Partition 2
```

**Kafka automatically rebalances partitions!**

---

## 🔄 Deserialization

### What is Deserialization?

**Deserialization** is the process of converting bytes back into Java objects. It's the opposite of serialization.

```
Producer Side (Patient Service):
PatientEvent object → serialize() → byte[] → Kafka

Consumer Side (Analytic Service):
Kafka → byte[] → deserialize() → PatientEvent object
```

### Configuration in application.properties

**Patient Service (Producer):**
```properties
# Converts String key to bytes
spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer

# Converts byte[] value to bytes (already bytes, so no conversion)
spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.ByteArraySerializer
```

**Analytic Service (Consumer):**
```properties
# Converts bytes back to String key
spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer

# Converts bytes back to byte[] value (no conversion needed)
spring.kafka.consumer.value-deserializer=org.apache.kafka.common.serialization.ByteArrayDeserializer
```

### Why ByteArrayDeserializer?

We use `ByteArrayDeserializer` because:
1. **Protocol Buffers** handles the actual deserialization
2. Kafka just delivers the raw bytes
3. We manually parse bytes into `PatientEvent` using `PatientEvent.parseFrom()`

### Deserialization Flow

```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {  // ⭐ Step 1: Receive raw bytes
    try {
        // ⭐ Step 2: Deserialize bytes to PatientEvent
        PatientEvent patientEvent = PatientEvent.parseFrom(event);

        // ⭐ Step 3: Access fields
        String patientId = patientEvent.getPatientId();
        String name = patientEvent.getName();
        String email = patientEvent.getEmail();
        String eventType = patientEvent.getEventType();

        log.info("Event received: [PatientId: {}, Name: {}, Email: {}, Event Type: {}]",
            patientId, name, email, eventType);

    } catch (InvalidProtocolBufferException e) {
        // ⭐ Step 4: Handle deserialization errors
        log.error("Error parsing event: {}", e.getMessage());
    }
}
```

### Common Deserializers

| Deserializer | Input | Output | Use Case |
|--------------|-------|--------|----------|
| `StringDeserializer` | bytes | String | Text messages |
| `ByteArrayDeserializer` | bytes | byte[] | Binary data, Protobuf |
| `JsonDeserializer` | bytes | Java object | JSON messages |
| `AvroDeserializer` | bytes | Avro object | Avro schema |
| Custom | bytes | Custom object | Special formats |

### Error Handling

**What if deserialization fails?**

```java
try {
    PatientEvent patientEvent = PatientEvent.parseFrom(event);
    // Process event
} catch (InvalidProtocolBufferException e) {
    // Option 1: Log and skip
    log.error("Invalid protobuf message: {}", e.getMessage());

    // Option 2: Send to dead letter queue (DLQ)
    // deadLetterQueueService.send(event);

    // Option 3: Throw exception (will retry or fail)
    // throw new RuntimeException("Failed to parse event", e);
}
```

**Best Practice:** Always wrap deserialization in try-catch to handle corrupt messages.

---

## ⚙️ Event Processing

### Current Implementation

```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    try {
        PatientEvent patientEvent = PatientEvent.parseFrom(event);
        log.info("Event received: [PatientId: {}, Name: {}, Email: {}, Event Type: {}]",
            patientEvent.getPatientId(),
            patientEvent.getName(),
            patientEvent.getEmail(),
            patientEvent.getEventType());
    } catch (InvalidProtocolBufferException e) {
        log.error("Error parsing event: {}", e.getMessage());
    }
}
```

**Current behavior:** Just logs the event (simple analytics)

### Real-World Processing Examples

**Example 1: Store in Database**
```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    try {
        PatientEvent patientEvent = PatientEvent.parseFrom(event);

        // Create analytics record
        PatientAnalytics analytics = new PatientAnalytics();
        analytics.setPatientId(patientEvent.getPatientId());
        analytics.setEventType(patientEvent.getEventType());
        analytics.setTimestamp(LocalDateTime.now());

        // Save to database
        analyticsRepository.save(analytics);

        log.info("Analytics saved for patient: {}", patientEvent.getPatientId());
    } catch (Exception e) {
        log.error("Error processing event: {}", e.getMessage());
    }
}
```

**Example 2: Update Metrics**
```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    try {
        PatientEvent patientEvent = PatientEvent.parseFrom(event);

        // Update metrics
        if ("PATIENT_CREATE".equals(patientEvent.getEventType())) {
            metricsService.incrementPatientCount();
            metricsService.recordPatientCreation(patientEvent.getPatientId());
        }

        log.info("Metrics updated for event: {}", patientEvent.getEventType());
    } catch (Exception e) {
        log.error("Error updating metrics: {}", e.getMessage());
    }
}
```


**Example 3: Aggregate Data**
```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    try {
        PatientEvent patientEvent = PatientEvent.parseFrom(event);

        // Aggregate by event type
        String eventType = patientEvent.getEventType();
        eventCountMap.merge(eventType, 1, Integer::sum);

        // Log aggregated stats every 100 events
        if (totalEvents.incrementAndGet() % 100 == 0) {
            log.info("Event statistics: {}", eventCountMap);
        }
    } catch (Exception e) {
        log.error("Error aggregating event: {}", e.getMessage());
    }
}
```

### Processing Patterns

| Pattern | Description | Use Case |
|---------|-------------|----------|
| **Log Only** | Just log the event | Debugging, monitoring |
| **Store** | Save to database | Historical analysis |
| **Transform** | Convert and forward | Data pipeline |
| **Aggregate** | Combine multiple events | Real-time analytics |
| **Filter** | Process only certain events | Selective processing |
| **Enrich** | Add additional data | Data enhancement |

---

## 🔄 Consumer vs Producer Comparison

### Side-by-Side Code Comparison

#### Patient Service (Kafka PRODUCER)

**File:** `patient-service/src/main/java/com/pm/patient_service/kafka/KafkaProducer.java`

```java
@Service  // ⭐ Regular Spring service
public class KafkaProducer {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;  // ⭐ Template for sending

    public KafkaProducer(KafkaTemplate<String, byte[]> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // ⭐ Method that SENDS events (called manually)
    public void sendEvent(Patient patient) {
        // Build event
        PatientEvent event = PatientEvent.newBuilder()
            .setPatientId(patient.getId().toString())
            .setName(patient.getName())
            .setEmail(patient.getEmail())
            .setEventType("PATIENT_CREATE")
            .build();

        // ⭐ Send to Kafka
        kafkaTemplate.send("patient", event.toByteArray());
        log.info("Event sent: {}", event);
    }
}
```

**Configuration (application.properties):**
```properties
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.ByteArraySerializer
```

#### Analytic Service (Kafka CONSUMER)

**File:** `analytic-service/src/main/java/com/pm/analyticservice/kafka/KafkaConsumer.java`

```java
@Service  // ⭐ Regular Spring service
public class KafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumer.class);

    // ⭐ Method that RECEIVES events (called automatically by Kafka)
    @KafkaListener(topics = "patient", groupId = "analytics-service")
    public void consumeEvent(byte[] event) {
        try {
            // ⭐ Parse event
            PatientEvent patientEvent = PatientEvent.parseFrom(event);

            log.info("Event received: [PatientId: {}, Name: {}, Email: {}, Event Type: {}]",
                patientEvent.getPatientId(),
                patientEvent.getName(),
                patientEvent.getEmail(),
                patientEvent.getEventType());
        } catch (InvalidProtocolBufferException e) {
            log.error("Error parsing event: {}", e.getMessage());
        }
    }
}
```

**Configuration (application.properties):**
```properties
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.apache.kafka.common.serialization.ByteArrayDeserializer
```

### Key Differences Table

| Aspect | Patient Service (PRODUCER) | Analytic Service (CONSUMER) |
|--------|----------------------------|------------------------------|
| **Annotation** | `@Service` | `@Service` + `@KafkaListener` |
| **Uses** | `KafkaTemplate<K,V>` | Method parameter (byte[]) |
| **Method Call** | Manual (from code) | Automatic (by Kafka) |
| **Direction** | Sends TO Kafka | Receives FROM Kafka |
| **Configuration** | Serializers | Deserializers |
| **Operation** | `kafkaTemplate.send()` | `PatientEvent.parseFrom()` |
| **Trigger** | Business logic | Message arrival |
| **Return Type** | void | void |
| **Error Handling** | Try-catch on send | Try-catch on parse |

### Communication Flow

```
┌──────────────────────┐
│  Patient Service     │
│  (PRODUCER)          │
│                      │
│  1. Create patient   │
│  2. Build event      │
│     PatientEvent     │
│  3. Serialize        │
│     .toByteArray()   │
│  4. Send to Kafka    │
│     kafkaTemplate    │
│     .send("patient") │
└──────────┬───────────┘
           │
           │ Kafka Topic: "patient"
           │ (stores messages)
           ↓
┌──────────────────────┐
│  Kafka Broker        │
│  Topic: "patient"    │
│  [msg1, msg2, msg3]  │
└──────────┬───────────┘
           │
           │ @KafkaListener polls
           │ for new messages
           ↓
┌──────────────────────┐
│  Analytic Service    │
│  (CONSUMER)          │
│                      │
│  5. Receive bytes    │
│  6. Deserialize      │
│     parseFrom(bytes) │
│  7. Process event    │
│     log.info()       │
└──────────────────────┘
```

### When to Use Producer vs Consumer

**Use Kafka Producer when:**
- You need to publish events to other services
- You want to decouple services
- You need asynchronous communication
- You want to broadcast events to multiple consumers

**Use Kafka Consumer when:**
- You need to react to events from other services
- You want to process events asynchronously
- You need to scale event processing
- You want to build event-driven features

**In our system:**
- Patient Service = Producer (publishes patient events)
- Analytic Service = Consumer (processes patient events)

---

## ⚠️ Error Handling in Consumers

### Common Error Scenarios

1. **Deserialization Errors** - Invalid message format
2. **Processing Errors** - Business logic failures
3. **Network Errors** - Kafka connection issues
4. **Resource Errors** - Database unavailable

### Error Handling Strategies

#### Strategy 1: Log and Continue (Current Implementation)

```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    try {
        PatientEvent patientEvent = PatientEvent.parseFrom(event);
        // Process event
    } catch (InvalidProtocolBufferException e) {
        log.error("Error parsing event: {}", e.getMessage());
        // ⭐ Continue to next message
    }
}
```

**Pros:** Simple, doesn't block processing
**Cons:** Loses failed messages

#### Strategy 2: Retry with Backoff

```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    int maxRetries = 3;
    int retryCount = 0;

    while (retryCount < maxRetries) {
        try {
            PatientEvent patientEvent = PatientEvent.parseFrom(event);
            processEvent(patientEvent);
            return;  // Success
        } catch (Exception e) {
            retryCount++;
            if (retryCount >= maxRetries) {
                log.error("Failed after {} retries: {}", maxRetries, e.getMessage());
                // Send to DLQ
            } else {
                Thread.sleep(1000 * retryCount);  // Exponential backoff
            }
        }
    }
}
```

**Pros:** Handles transient failures
**Cons:** Blocks processing during retries



#### Strategy 3: Dead Letter Queue (DLQ)

```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    try {
        PatientEvent patientEvent = PatientEvent.parseFrom(event);
        processEvent(patientEvent);
    } catch (Exception e) {
        log.error("Failed to process event, sending to DLQ: {}", e.getMessage());
        // ⭐ Send failed message to Dead Letter Queue
        kafkaTemplate.send("patient-dlq", event);
    }
}
```

**Pros:** Preserves failed messages for later analysis
**Cons:** Requires additional topic and processing logic

#### Strategy 4: Spring Retry with @Retryable

```java
@Service
public class KafkaConsumer {

    @KafkaListener(topics = "patient", groupId = "analytics-service")
    @Retryable(
        value = {Exception.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public void consumeEvent(byte[] event) {
        PatientEvent patientEvent = PatientEvent.parseFrom(event);
        processEvent(patientEvent);  // Will retry 3 times with exponential backoff
    }

    @Recover
    public void recover(Exception e, byte[] event) {
        log.error("All retries failed, sending to DLQ: {}", e.getMessage());
        kafkaTemplate.send("patient-dlq", event);
    }
}
```

**Pros:** Declarative, clean code, automatic retry
**Cons:** Requires Spring Retry dependency

### Error Handling Comparison

| Strategy | Complexity | Data Loss | Performance | Best For |
|----------|------------|-----------|-------------|----------|
| Log & Continue | Low | High | Fast | Non-critical events |
| Retry with Backoff | Medium | Low | Slow | Transient failures |
| Dead Letter Queue | Medium | None | Medium | Critical events |
| Spring @Retryable | Low | None | Medium | Production systems |

---

## 🔄 Complete Event Flow

### End-to-End Flow: Patient Creation to Analytics

```
Step 1: User creates patient via API
┌─────────────────────────────────────┐
│ POST /api/patients                  │
│ {                                   │
│   "name": "John Doe",               │
│   "email": "john@example.com"       │
│ }                                   │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 2: Patient Service processes request
┌─────────────────────────────────────┐
│ PatientController.createPatient()   │
│   ↓                                 │
│ PatientService.createPatient()      │
│   ↓                                 │
│ patientRepository.save(patient)     │
│   ↓                                 │
│ kafkaProducer.sendEvent(patient) ⭐ │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 3: Event published to Kafka
┌─────────────────────────────────────┐
│ KafkaProducer.sendEvent()           │
│   ↓                                 │
│ PatientEvent.newBuilder()           │
│   .setPatientId(...)                │
│   .setName(...)                     │
│   .setEmail(...)                    │
│   .setEventType("PATIENT_CREATE")   │
│   .build()                          │
│   ↓                                 │
│ kafkaTemplate.send("patient", ...)  │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 4: Kafka stores message
┌─────────────────────────────────────┐
│ Kafka Broker                        │
│ Topic: "patient"                    │
│ Partition: 0                        │
│ Offset: 12345                       │
│ Message: [byte array]               │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 5: Analytic Service polls Kafka
┌─────────────────────────────────────┐
│ @KafkaListener polls every 100ms    │
│   ↓                                 │
│ New message detected!               │
│   ↓                                 │
│ consumeEvent(byte[] event) called ⭐│
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 6: Event deserialized and processed
┌─────────────────────────────────────┐
│ KafkaConsumer.consumeEvent()        │
│   ↓                                 │
│ PatientEvent.parseFrom(event)       │
│   ↓                                 │
│ log.info("Event received: ...")     │
│   ↓                                 │
│ Offset committed automatically      │
└─────────────────────────────────────┘
```

### Timing and Asynchronous Nature

**Key Point:** Steps 1-3 happen **synchronously** (user waits), but steps 4-6 happen **asynchronously** (user doesn't wait).

```
User Request Timeline:
0ms    - POST /api/patients
10ms   - Save to database
15ms   - Send to Kafka
20ms   - Return 201 Created to user ✅ (User sees response)

Background Processing (Asynchronous):
25ms   - Kafka stores message
100ms  - Analytic Service polls
105ms  - Event consumed and logged
```

**User gets response in 20ms, analytics happens in background!**

---

## 📊 Offsets and Commit Strategies

### What are Offsets?

**Offset** = Position of a message in a Kafka partition. It's like a bookmark.

```
Partition 0:
┌─────┬─────┬─────┬─────┬─────┬─────┐
│ msg │ msg │ msg │ msg │ msg │ msg │
│  0  │  1  │  2  │  3  │  4  │  5  │
└─────┴─────┴─────┴─────┴─────┴─────┘
              ↑
         Offset 2 (Consumer has read up to here)
```

### Why Track Offsets?

- **Resume from where you left off** after restart
- **Avoid processing same message twice**
- **Track progress** of consumer

### Commit Strategies

#### 1. Auto-Commit (Default)

```properties
# application.properties
spring.kafka.consumer.enable-auto-commit=true
spring.kafka.consumer.auto-commit-interval=5000  # Every 5 seconds
```

**How it works:**
- Kafka automatically commits offset every 5 seconds
- Simple, no code needed
- **Risk:** If consumer crashes between commits, may reprocess messages

#### 2. Manual Commit

```java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(ConsumerRecord<String, byte[]> record, Acknowledgment ack) {
    try {
        PatientEvent patientEvent = PatientEvent.parseFrom(record.value());
        processEvent(patientEvent);

        // ⭐ Manually commit offset after successful processing
        ack.acknowledge();
    } catch (Exception e) {
        log.error("Failed to process, will retry: {}", e.getMessage());
        // Don't commit - message will be reprocessed
    }
}
```

**Configuration:**
```properties
spring.kafka.consumer.enable-auto-commit=false
spring.kafka.listener.ack-mode=MANUAL
```

### Delivery Guarantees

| Strategy | Guarantee | Description | Risk |
|----------|-----------|-------------|------|
| **At-most-once** | Message processed 0 or 1 times | Commit before processing | Data loss |
| **At-least-once** | Message processed 1+ times | Commit after processing | Duplicates |
| **Exactly-once** | Message processed exactly 1 time | Transactional processing | Complex |

**Our current setup:** At-least-once (auto-commit after processing)

---

## 🎓 Key Learning Points

### 1. Kafka Consumer Basics
- Consumers **subscribe** to topics and **poll** for messages
- `@KafkaListener` automates the polling and invocation
- Consumers track progress using **offsets**

### 2. Consumer Groups
- Multiple consumers in same group = **load balancing**
- Different consumer groups = **independent processing**
- Kafka automatically **rebalances** partitions

### 3. Deserialization
- Consumer receives **raw bytes** from Kafka
- Use `ByteArrayDeserializer` for Protocol Buffers
- Always handle `InvalidProtocolBufferException`

### 4. Error Handling
- **Log & Continue** - Simple but loses data
- **Retry** - Handles transient failures
- **Dead Letter Queue** - Preserves failed messages
- **Spring @Retryable** - Clean, declarative approach

### 5. Producer vs Consumer
- **Producer** = Sends messages (manual trigger)
- **Consumer** = Receives messages (automatic trigger)
- Both use Protocol Buffers for serialization

### 6. Asynchronous Processing
- User doesn't wait for analytics processing
- Events processed in background
- Improves response time and scalability

---

## 🚀 Running the Service

### Prerequisites

1. **Kafka and Zookeeper running:**
```bash
# Start Zookeeper
bin/zookeeper-server-start.sh config/zookeeper.properties

# Start Kafka
bin/kafka-server-start.sh config/server.properties
```

2. **Patient Service running** (to publish events)

### Start Analytic Service

```bash
cd analytic-service
mvn spring-boot:run
```

**Expected output:**
```
2024-02-12 10:00:00 INFO  AnalyticServiceApplication - Starting AnalyticServiceApplication
2024-02-12 10:00:01 INFO  KafkaConsumer - Kafka consumer started, listening to topic: patient
2024-02-12 10:00:01 INFO  AnalyticServiceApplication - Started on port 4002
```

### Testing

1. **Create a patient in Patient Service:**
```bash
curl -X POST http://localhost:4000/api/patients \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "email": "john@example.com",
    "phone": "1234567890",
    "address": "123 Main St"
  }'
```

2. **Check Analytic Service logs:**
```
2024-02-12 10:01:00 INFO  KafkaConsumer - Event received: [PatientId: 1, Name: John Doe, Email: john@example.com, Event Type: PATIENT_CREATE]
```

**Success!** The event was consumed and logged.

---

## 📦 Key Dependencies

### pom.xml

```xml
<!-- Kafka Support -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-kafka</artifactId>
</dependency>

<!-- Protocol Buffers -->
<dependency>
    <groupId>com.google.protobuf</groupId>
    <artifactId>protobuf-java</artifactId>
    <version>4.29.1</version>
</dependency>

<!-- Web (for health checks) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId>
</dependency>
```

### Build Plugins

```xml
<!-- Protobuf Compiler -->
<plugin>
    <groupId>org.xolstice.maven.plugins</groupId>
    <artifactId>protobuf-maven-plugin</artifactId>
    <version>0.6.1</version>
    <configuration>
        <protocArtifact>com.google.protobuf:protoc:4.29.1:exe:${os.detected.classifier}</protocArtifact>
    </configuration>
    <executions>
        <execution>
            <goals>
                <goal>compile</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

**What it does:** Generates Java classes from `.proto` files during build.

---

## 🔗 Integration with Other Services

### Patient Service Integration

**Patient Service publishes events:**
```java
// In PatientService.java
public PatientResponseDTO createPatient(PatientRequestDTO dto) {
    Patient patient = patientRepository.save(...);
    kafkaProducer.sendEvent(patient);  // ⭐ Publishes to Kafka
    return mapper.toResponseDTO(patient);
}
```

**Analytic Service consumes events:**
```java
// In KafkaConsumer.java
@KafkaListener(topics = "patient", groupId = "analytics-service")
public void consumeEvent(byte[] event) {
    PatientEvent patientEvent = PatientEvent.parseFrom(event);  // ⭐ Consumes from Kafka
    log.info("Event received: ...");
}
```

**Communication:** Asynchronous via Kafka topic `patient`

### Future Integrations

**Potential consumers of patient events:**
- **Notification Service** - Send email/SMS notifications
- **Audit Service** - Log all patient changes
- **Reporting Service** - Generate reports
- **Search Service** - Update search index

**All can consume the SAME events independently!**

---

## 📊 Comparison Summary

### All Services Documented So Far

| Service | Port | Key Technology | New Concepts Covered |
|---------|------|----------------|----------------------|
| **Patient Service** | 4000 | REST, JPA, Kafka Producer, gRPC Client | Spring Boot basics, JPA, DTOs, Kafka Producer, Protocol Buffers, gRPC Client |
| **Auth Service** | 4005 | JWT, Spring Security | JWT tokens, BCrypt hashing, Spring Security, Validation, Optional pattern |
| **Billing Service** | 4001, 9001 | gRPC Server | @GrpcService, StreamObserver, ImplBase, Dual ports, gRPC Server |
| **Analytic Service** | 4002 | Kafka Consumer | @KafkaListener, Consumer Groups, Deserialization, Offsets, Error handling in consumers |

### Technology Stack Summary

```
┌─────────────────────────────────────────────────────────┐
│                    API Gateway (4004)                   │
│                  (Routing, JWT validation)              │
└────────────┬────────────┬────────────┬──────────────────┘
             │            │            │
    ┌────────▼───┐  ┌────▼─────┐  ┌──▼──────────┐
    │  Patient   │  │   Auth   │  │   Billing   │
    │  Service   │  │  Service │  │   Service   │
    │  (4000)    │  │  (4005)  │  │ (4001/9001) │
    └──────┬─────┘  └──────────┘  └──────▲──────┘
           │                              │
           │ Kafka Events                 │ gRPC
           │                              │
    ┌──────▼──────────────────────────────┴──────┐
    │         Kafka Topic: "patient"             │
    └──────┬─────────────────────────────────────┘
           │
    ┌──────▼──────┐
    │  Analytic   │
    │  Service    │
    │   (4002)    │
    └─────────────┘
```

---

## 🎉 Congratulations!

You now understand:
- ✅ How Kafka Consumers work
- ✅ The difference between Producers and Consumers
- ✅ How `@KafkaListener` automates message consumption
- ✅ Consumer groups and load balancing
- ✅ Deserialization with Protocol Buffers
- ✅ Error handling strategies
- ✅ Offset management and commit strategies
- ✅ Event-driven architecture patterns

**Next Steps:**
- Explore API Gateway (routing, JWT validation)
- Learn about Infrastructure (AWS CDK, ECS, RDS, MSK)
- Build your own Kafka consumers and producers!

