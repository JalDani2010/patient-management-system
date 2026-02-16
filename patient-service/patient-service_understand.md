# Patient Service - Complete Technical Understanding Guide

## 📚 Table of Contents
1. [Overview](#overview)
2. [Folder Structure](#folder-structure)
3. [Core Java Concepts](#core-java-concepts)
4. [Spring Boot Framework](#spring-boot-framework)
5. [Database & JPA](#database--jpa)
6. [Kafka Integration](#kafka-integration)
7. [gRPC Communication](#grpc-communication)
8. [Docker Containerization](#docker-containerization)
9. [Maven Build Tool](#maven-build-tool)
10. [API Documentation](#api-documentation)

---

## 🎯 Overview

**Patient Service** is a microservice responsible for managing patient data in the healthcare system. It:
- Stores patient information (name, email, address, date of birth)
- Exposes REST APIs for CRUD operations
- Publishes events to Kafka when patients are created
- Communicates with Billing Service using gRPC
- Runs on port **4000**

---

## 📁 Folder Structure

```
patient-service/
├── src/
│   ├── main/
│   │   ├── java/com/pm/patient_service/
│   │   │   ├── PatientServiceApplication.java    # Main entry point
│   │   │   ├── config/                           # Configuration classes
│   │   │   │   └── KafkaConfig.java             # Kafka setup
│   │   │   ├── controller/                       # REST API endpoints
│   │   │   │   └── PatientController.java       # HTTP request handlers
│   │   │   ├── dto/                              # Data Transfer Objects
│   │   │   │   ├── PatientRequestDTO.java       # Input data structure
│   │   │   │   └── PatientResponseDTO.java      # Output data structure
│   │   │   ├── exception/                        # Custom error handling
│   │   │   ├── grpc/                             # gRPC client
│   │   │   │   └── BillingServiceGrpcClient.java
│   │   │   ├── kafka/                            # Kafka producer
│   │   │   │   └── KafkaProducer.java
│   │   │   ├── mapper/                           # Data conversion
│   │   │   │   ├── PatientMapper.java           # Entity ↔ DTO conversion
│   │   │   │   └── GlobalExceptionHandler.java  # Error responses
│   │   │   ├── model/                            # Database entities
│   │   │   │   └── Patient.java                 # Patient table mapping
│   │   │   ├── repository/                       # Database access
│   │   │   │   └── PatientRepository.java       # JPA repository
│   │   │   └── service/                          # Business logic
│   │   │       └── PatientService.java          # Core operations
│   │   ├── proto/                                # Protocol Buffer definitions
│   │   │   ├── billing_service.proto            # gRPC contract
│   │   │   └── patient_event.proto              # Kafka message format
│   │   └── resources/
│   │       ├── application.properties            # Configuration file
│   │       └── data.sql                          # Initial database data
│   └── test/                                     # Unit tests
├── Dockerfile                                     # Container image definition
├── pom.xml                                        # Maven dependencies
└── mvnw, mvnw.cmd                                # Maven wrapper scripts
```

---

## ☕ Core Java Concepts

### 1. **Object-Oriented Programming (OOP)**

#### **Classes and Objects**
- **Class**: Blueprint for creating objects
- **Object**: Instance of a class

**Example from Patient.java:**
```java
@Entity
public class Patient {
    private UUID id;
    private String name;
    private String email;
    // ... more fields
}
```
- `Patient` is a **class** (template)
- When you create a patient, you create an **object** (actual instance)

#### **Encapsulation**
Hiding internal data and providing controlled access through methods.

```java
private String name;  // Private field (hidden)

public String getName() {  // Public getter (controlled access)
    return name;
}

public void setName(String name) {  // Public setter (controlled modification)
    this.name = name;
}
```

**Why?** Protects data from unauthorized access and maintains data integrity.

#### **Inheritance**
Not heavily used in this service, but the concept: Child class inherits properties from parent class.

#### **Polymorphism**
Same method name, different implementations.

**Example:**
```java
// Interface defines contract
public interface PatientRepository extends JpaRepository<Patient, UUID> {
    boolean existsByEmail(String email);
}
```

### 2. **Java Annotations**
Special markers that provide metadata to the compiler/framework.

| Annotation | Purpose | Example |
|------------|---------|---------|
| `@Entity` | Marks class as database table | `@Entity public class Patient` |
| `@Service` | Marks class as business logic layer | `@Service public class PatientService` |
| `@RestController` | Marks class as REST API handler | `@RestController public class PatientController` |
| `@Autowired` | Automatic dependency injection | Spring injects dependencies |
| `@GetMapping` | Maps HTTP GET requests | `@GetMapping("/api/patients")` |
| `@PostMapping` | Maps HTTP POST requests | `@PostMapping("/api/patients")` |

### 3. **Dependency Injection (DI)**
Instead of creating objects manually, Spring creates and injects them.

**Without DI (Manual):**
```java
public class PatientService {
    private PatientRepository repo = new PatientRepository(); // Manual creation
}
```

**With DI (Spring):**
```java
@Service
public class PatientService {
    private final PatientRepository patientRepository;


---

## 🌱 Spring Boot Framework

### What is Spring Boot?
Spring Boot is a framework that simplifies building Java applications. It provides:
- **Auto-configuration**: Automatically sets up common components
- **Embedded server**: No need for external Tomcat/Jetty
- **Dependency management**: Easy library integration
- **Production-ready features**: Health checks, metrics, logging

### Key Components in Patient Service

#### 1. **Application Entry Point**
```java
@SpringBootApplication
public class PatientServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(PatientServiceApplication.class, args);
    }
}
```
- `@SpringBootApplication`: Combines 3 annotations:
  - `@Configuration`: Defines beans
  - `@EnableAutoConfiguration`: Auto-configures Spring
  - `@ComponentScan`: Scans for components

#### 2. **Layered Architecture**

```
┌─────────────────────────────────────┐
│   Controller Layer (REST APIs)      │  ← Handles HTTP requests
├─────────────────────────────────────┤
│   Service Layer (Business Logic)    │  ← Core operations
├─────────────────────────────────────┤
│   Repository Layer (Data Access)    │  ← Database operations
├─────────────────────────────────────┤
│   Model Layer (Entities)            │  ← Database tables
└─────────────────────────────────────┘
```

**Flow Example: Creating a Patient**
1. **Controller** receives HTTP POST request
2. **Service** validates and processes data
3. **Repository** saves to database
4. **Service** calls gRPC client and Kafka producer
5. **Controller** returns HTTP response

#### 3. **Configuration with application.properties**
```properties
spring.application.name=patient-service
server.port=4000
spring.kafka.bootstrap-servers=localhost:9092
```

**What it does:**
- Sets service name
- Defines port number
- Configures Kafka connection

---

## 🗄️ Database & JPA

### What is JPA (Java Persistence API)?
JPA is a specification for managing relational data in Java. It maps Java objects to database tables.

### Hibernate
Hibernate is the **implementation** of JPA used in this project.

### Entity Mapping

#### **Patient Entity (Patient.java)**
```java
@Entity  // Marks this class as a database table
public class Patient {

    @Id  // Primary key
    @GeneratedValue(strategy = GenerationType.AUTO)  // Auto-generate UUID
    private UUID id;

    @NotNull  // Cannot be null
    private String name;

    @Email  // Must be valid email format
    @Column(unique = true)  // Unique constraint
    private String email;

    @NotNull
    private String address;

    @NotNull
    private LocalDate dateOfBirth;

    @NotNull
    @Column(name = "registered_date")  // Maps to 'registered_date' column
    private LocalDate registeredDate;
}
```

**Database Table Created:**
```sql
CREATE TABLE patient (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    address VARCHAR(255) NOT NULL,
    date_of_birth DATE NOT NULL,
    registered_date DATE NOT NULL
);
```

### Repository Pattern

#### **PatientRepository.java**
```java
public interface PatientRepository extends JpaRepository<Patient, UUID> {
    boolean existsByEmail(String email);
}
```

**What JpaRepository provides (automatically):**
- `save(Patient)` - Insert/Update
- `findAll()` - Get all patients
- `findById(UUID)` - Get by ID
- `deleteById(UUID)` - Delete by ID
- `existsById(UUID)` - Check existence

**Custom method:**
- `existsByEmail(String email)` - Spring generates SQL automatically!

**Generated SQL:**
```sql
SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END
FROM Patient p
WHERE p.email = ?
```

### Data Transfer Objects (DTOs)

**Why DTOs?**
- Separate internal data structure from API responses
- Control what data is exposed
- Add validation rules

**PatientRequestDTO.java** (Input):
```java
public class PatientRequestDTO {
    private String name;
    private String email;
    private String address;
    private LocalDate dateOfBirth;
    // No ID - will be generated
}
```

**PatientResponseDTO.java** (Output):
```java
public class PatientResponseDTO {
    private UUID id;
    private String name;
    private String email;
    private String address;
    private LocalDate dateOfBirth;
    private LocalDate registeredDate;
}
```

### Mapper Pattern

**PatientMapper.java** converts between Entity and DTO:
```java
public class PatientMapper {
    public static PatientResponseDTO mapToDTO(Patient patient) {
        // Convert Patient entity to PatientResponseDTO
    }

    public static Patient mapToEntity(PatientRequestDTO dto) {
        // Convert PatientRequestDTO to Patient entity
    }
}
```


---

## 📨 Kafka Integration

### What is Apache Kafka?
Kafka is a **distributed event streaming platform** used for:
- Publishing and subscribing to streams of events
- Storing events durably
- Processing events in real-time

**Think of it like:** A messaging system where services can send and receive messages asynchronously.

### Key Kafka Concepts

#### 1. **Producer**
Sends messages to Kafka topics.

#### 2. **Consumer**
Reads messages from Kafka topics.

#### 3. **Topic**
A category/channel where messages are published.
- Example: `patient` topic

#### 4. **Broker**
Kafka server that stores and serves messages.

#### 5. **Bootstrap Servers**
Initial connection point to Kafka cluster.
- Example: `localhost:9092`

### Kafka in Patient Service

#### **Configuration (KafkaConfig.java)**
```java
@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, byte[]> producerFactory() {
        Map<String, Object> configProps = new HashMap<>();
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        return new DefaultKafkaProducerFactory<>(configProps);
    }

    @Bean
    public KafkaTemplate<String, byte[]> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }
}
```

**What this does:**
- Connects to Kafka at `localhost:9092`
- Configures serializers (converts Java objects to bytes)
- Creates `KafkaTemplate` for sending messages

#### **Producer (KafkaProducer.java)**
```java
@Service
public class KafkaProducer {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;

    public void sendEvent(Patient patient) {
        PatientEvent event = PatientEvent.newBuilder()
                .setPatientId(patient.getId().toString())
                .setName(patient.getName())
                .setEmail(patient.getEmail())
                .setEventType("PATIENT_CREATE")
                .build();

        kafkaTemplate.send("patient", event.toByteArray());
        log.info("Event sent: {}", event);
    }
}
```

**Flow:**
1. Create `PatientEvent` using Protocol Buffers
2. Convert to byte array
3. Send to `patient` topic
4. Analytic Service consumes this event

### Protocol Buffers (Protobuf)

**What is Protobuf?**
A language-neutral, platform-neutral way to serialize structured data.

**patient_event.proto:**
```protobuf
syntax = "proto3";

option java_package = "patient_event";
option java_outer_classname = "PatientEvent";

message PatientEvent {
    string patient_id = 1;
    string name = 2;
    string email = 3;
    string event_type = 4;
}
```

**Benefits:**
- Smaller message size than JSON
- Faster serialization/deserialization
- Strong typing
- Backward/forward compatibility

**Generated Java Class:**
Maven plugin generates `PatientEvent.java` from `.proto` file.

### Event-Driven Architecture

```
┌──────────────────┐
│ Patient Service  │
│                  │
│ 1. Save patient  │
│ 2. Send event ───┼──→ Kafka Topic: "patient"
└──────────────────┘
                              │
                              ↓
                    ┌──────────────────┐
                    │ Analytic Service │
                    │                  │
                    │ Consumes event   │
                    │ Logs analytics   │
                    └──────────────────┘
```

**Benefits:**
- **Decoupling**: Services don't need to know about each other
- **Scalability**: Multiple consumers can process events
- **Reliability**: Events are stored in Kafka
- **Asynchronous**: Non-blocking communication

---

## 🔌 gRPC Communication

### What is gRPC?
gRPC is a high-performance **Remote Procedure Call (RPC)** framework.

**Think of it like:** Calling a function in another service as if it's local.

### gRPC vs REST

| Feature | gRPC | REST |
|---------|------|------|
| Protocol | HTTP/2 | HTTP/1.1 |
| Data Format | Protocol Buffers (binary) | JSON (text) |
| Performance | Faster | Slower |
| Streaming | Bidirectional | Limited |
| Browser Support | Limited | Full |

### gRPC in Patient Service

#### **Proto Definition (billing_service.proto)**
```protobuf
syntax = "proto3";

option java_package = "billing_service";

service BillingService {
    rpc CreateBillingAccount(CreateBillingAccountRequest) returns (CreateBillingAccountResponse);
}

message CreateBillingAccountRequest {
    string patient_id = 1;
    string name = 2;
    string email = 3;
}

message CreateBillingAccountResponse {
    string billing_account_id = 1;
    string patient_id = 2;
    string message = 3;
}
```

**What this defines:**
- Service name: `BillingService`
- Method: `CreateBillingAccount`
- Request message structure
- Response message structure

#### **gRPC Client (BillingServiceGrpcClient.java)**
```java
@Service
public class BillingServiceGrpcClient {

    private final BillingServiceGrpc.BillingServiceBlockingStub billingServiceStub;

    public BillingServiceGrpcClient() {
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress("localhost", 9001)
                .usePlaintext()
                .build();

        this.billingServiceStub = BillingServiceGrpc.newBlockingStub(channel);
    }

    public void createBillingAccount(String patientId, String name, String email) {
        CreateBillingAccountRequest request = CreateBillingAccountRequest.newBuilder()
                .setPatientId(patientId)
                .setName(name)
                .setEmail(email)
                .build();

        CreateBillingAccountResponse response = billingServiceStub.createBillingAccount(request);
        log.info("Billing account created: {}", response.getMessage());
    }
}
```

**Flow:**
1. Create gRPC channel to `localhost:9001`
2. Create blocking stub (synchronous calls)
3. Build request message
4. Call remote method
5. Receive response

### Synchronous Communication

```
┌──────────────────┐                    ┌──────────────────┐
│ Patient Service  │                    │ Billing Service  │
│                  │                    │                  │
│ 1. Save patient  │                    │                  │
│ 2. Call gRPC ────┼──→ (waits) ───────→│ Create billing   │
│ 3. Get response ←┼────────────────────┤ Return response  │
│ 4. Continue      │                    │                  │
└──────────────────┘                    └──────────────────┘
```

**When to use gRPC:**
- Internal microservice communication
- Need high performance
- Strong typing required
- Streaming data



---

## 🐳 Docker Containerization

### What is Docker?
Docker is a platform for packaging applications into **containers** - lightweight, portable units that include everything needed to run the application.

**Think of it like:** Shipping containers for software - same container runs anywhere.

### Key Docker Concepts

#### 1. **Image**
A blueprint/template for creating containers.
- Contains application code, runtime, libraries, dependencies

#### 2. **Container**
A running instance of an image.
- Isolated environment
- Runs on any machine with Docker

#### 3. **Dockerfile**
Instructions for building a Docker image.

### Patient Service Dockerfile

```dockerfile
# ---------- BUILD STAGE ----------
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests

# ---------- RUNTIME STAGE ----------
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 4000

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Multi-Stage Build Explained

#### **Stage 1: Builder (Build the application)**
```dockerfile
FROM maven:3.9.9-eclipse-temurin-21 AS builder
```
- Base image: Maven 3.9.9 with Java 21
- Named `builder` for reference

```dockerfile
WORKDIR /app
```
- Set working directory to `/app`

```dockerfile
COPY pom.xml .
RUN mvn dependency:go-offline -B
```
- Copy `pom.xml` first (for caching)
- Download all dependencies
- `-B`: Batch mode (non-interactive)

```dockerfile
COPY src ./src
RUN mvn clean package -DskipTests
```
- Copy source code
- Build JAR file
- Skip tests for faster build

#### **Stage 2: Runtime (Run the application)**
```dockerfile
FROM eclipse-temurin:21-jre
```
- Base image: Java 21 JRE (smaller than JDK)
- Only runtime, no build tools

```dockerfile
COPY --from=builder /app/target/*.jar app.jar
```
- Copy JAR from builder stage
- Only the compiled JAR, not source code

```dockerfile
EXPOSE 4000
```
- Document that container listens on port 4000
- Doesn't actually publish the port

```dockerfile
ENTRYPOINT ["java", "-jar", "app.jar"]
```
- Command to run when container starts

### Benefits of Multi-Stage Build

| Aspect | Single-Stage | Multi-Stage |
|--------|--------------|-------------|
| Image Size | ~800 MB | ~300 MB |
| Contains | Source code, Maven, JDK | Only JAR, JRE |
| Security | More attack surface | Minimal surface |
| Build Time | Slower | Faster (caching) |

### Docker Commands

```bash
# Build image
docker build -t patient-service:latest .

# Run container
docker run -p 4000:4000 patient-service:latest

# List running containers
docker ps

# Stop container
docker stop <container-id>

# View logs
docker logs <container-id>
```

### Docker Compose (for multiple services)
```yaml
services:
  patient-service:
    build: ./patient-service
    ports:
      - "4000:4000"
    environment:
      - SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092
    depends_on:
      - kafka
      - postgres
```

---

## 🔨 Maven Build Tool

### What is Maven?
Maven is a **build automation and dependency management** tool for Java projects.

**Think of it like:** npm for Node.js, pip for Python.

### Key Maven Concepts

#### 1. **POM (Project Object Model)**
`pom.xml` - Configuration file that defines:
- Project information
- Dependencies
- Build plugins
- Build configuration

#### 2. **Dependencies**
External libraries your project needs.

#### 3. **Plugins**
Tools that extend Maven's functionality.

#### 4. **Build Lifecycle**
Phases: compile → test → package → install → deploy

### Patient Service pom.xml

#### **Project Information**
```xml
<groupId>com.pm</groupId>
<artifactId>patient_service</artifactId>
<version>0.0.1-SNAPSHOT</version>
```
- `groupId`: Organization identifier
- `artifactId`: Project name
- `version`: Project version

#### **Parent POM**
```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.0.2</version>
</parent>
```
- Inherits Spring Boot configuration
- Provides dependency versions
- Configures plugins

#### **Properties**
```xml
<properties>
    <java.version>21</java.version>
</properties>
```
- Java version to use

#### **Key Dependencies**

**Spring Boot Starter Web**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
```
- REST API support
- Embedded Tomcat server
- JSON serialization

**Spring Boot Starter Data JPA**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
```
- JPA/Hibernate support
- Database operations
- Repository pattern

**PostgreSQL Driver**
```xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```
- PostgreSQL database connectivity

**Spring Kafka**
```xml
<dependency>
    <groupId>org.springframework.kafka</groupId>
    <artifactId>spring-kafka</artifactId>
</dependency>
```
- Kafka integration
- Producer/Consumer support

**gRPC Dependencies**
```xml
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-netty-shaded</artifactId>
    <version>1.69.0</version>
</dependency>
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-protobuf</artifactId>
    <version>1.69.0</version>
</dependency>
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-stub</artifactId>
    <version>1.69.0</version>
</dependency>
```
- gRPC client/server support
- Protocol Buffers

**Protocol Buffers**
```xml
<dependency>
    <groupId>com.google.protobuf</groupId>
    <artifactId>protobuf-java</artifactId>
    <version>3.25.5</version>
</dependency>
```
- Protobuf serialization

#### **Build Plugins**

**Spring Boot Maven Plugin**
```xml
<plugin>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-maven-plugin</artifactId>
</plugin>
```
- Creates executable JAR
- Packages dependencies

**Protobuf Maven Plugin**
```xml
<plugin>
    <groupId>org.xolstice.maven.plugins</groupId>
    <artifactId>protobuf-maven-plugin</artifactId>
    <version>0.6.1</version>
    <configuration>
        <protocArtifact>com.google.protobuf:protoc:3.25.5:exe:${os.detected.classifier}</protocArtifact>
        <pluginId>grpc-java</pluginId>
        <pluginArtifact>io.grpc:protoc-gen-grpc-java:1.69.0:exe:${os.detected.classifier}</pluginArtifact>
    </configuration>
    <executions>
        <execution>
            <goals>
                <goal>compile</goal>
                <goal>compile-custom</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```
- Generates Java classes from `.proto` files
- Runs during compilation

### Maven Commands

```bash
# Clean build artifacts
mvn clean

# Compile code
mvn compile

# Run tests
mvn test

# Package as JAR
mvn package

# Install to local repository
mvn install

# Run application
mvn spring-boot:run

# Skip tests
mvn package -DskipTests
```

### Maven Wrapper (mvnw)
- Included scripts: `mvnw` (Linux/Mac), `mvnw.cmd` (Windows)
- Downloads correct Maven version automatically
- No need to install Maven globally

```bash
# Use wrapper instead of mvn
./mvnw clean package
```

---

## 📖 API Documentation

### REST API Endpoints

#### **1. Get All Patients**
```http
GET /api/patients
Authorization: Bearer <JWT_TOKEN>
```

**Response:**
```json
[
  {
    "id": "123e4567-e89b-12d3-a456-426614174000",
    "name": "John Doe",
    "email": "john.doe@example.com",
    "address": "123 Main St, Springfield",
    "dateOfBirth": "1985-06-15",
    "registeredDate": "2024-01-10"
  }
]
```

#### **2. Get Patient by ID**
```http
GET /api/patients/{id}
Authorization: Bearer <JWT_TOKEN>
```

**Response:**
```json
{
  "id": "123e4567-e89b-12d3-a456-426614174000",
  "name": "John Doe",
  "email": "john.doe@example.com",
  "address": "123 Main St, Springfield",
  "dateOfBirth": "1985-06-15",
  "registeredDate": "2024-01-10"
}
```

#### **3. Create Patient**
```http
POST /api/patients
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

{
  "name": "Jane Smith",
  "email": "jane.smith@example.com",
  "address": "456 Elm St, Shelbyville",
  "dateOfBirth": "1990-09-23"
}
```

**Response:**
```json
{
  "id": "generated-uuid",
  "name": "Jane Smith",
  "email": "jane.smith@example.com",
  "address": "456 Elm St, Shelbyville",
  "dateOfBirth": "1990-09-23",
  "registeredDate": "2024-02-10"
}
```

**Side Effects:**
1. Creates billing account via gRPC
2. Publishes event to Kafka

#### **4. Update Patient**
```http
PUT /api/patients/{id}
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

{
  "name": "Jane Smith Updated",
  "email": "jane.smith@example.com",
  "address": "789 Oak St, Capital City",
  "dateOfBirth": "1990-09-23"
}
```

#### **5. Delete Patient**
```http
DELETE /api/patients/{id}
Authorization: Bearer <JWT_TOKEN>
```

### OpenAPI/Swagger Documentation

The service uses **SpringDoc OpenAPI** for automatic API documentation.

**Access Swagger UI:**
```
http://localhost:4000/swagger-ui.html
```

**Annotations used:**
```java
@Tag(name = "Patient API", description = "API for managing patients")
@Operation(summary = "Get all patients", description = "Returns a list of all patients")
```

---

## 🔄 Complete Request Flow

### Creating a Patient - Step by Step

```
1. Client sends HTTP POST request
   ↓
2. API Gateway validates JWT token
   ↓
3. Request forwarded to Patient Service
   ↓
4. PatientController receives request
   ↓
5. PatientService.createPatient() called
   ↓
6. Check if email exists (PatientRepository)
   ↓
7. Save patient to database (PatientRepository)
   ↓
8. Call BillingServiceGrpcClient (synchronous)
   ↓
9. Billing Service creates billing account
   ↓
10. Send event to Kafka (asynchronous)
   ↓
11. Analytic Service consumes event
   ↓
12. Return response to client
```

### Error Handling

**GlobalExceptionHandler.java** handles exceptions:

```java
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleEmailExists(EmailAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler(PatientNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(PatientNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(ex.getMessage()));
    }
}
```

---

## 🎓 Key Learning Points

### 1. **Microservices Architecture**
- Each service has a single responsibility
- Services communicate via REST, gRPC, and Kafka
- Independent deployment and scaling

### 2. **Synchronous vs Asynchronous Communication**
- **Synchronous (gRPC)**: Wait for response, immediate consistency
- **Asynchronous (Kafka)**: Fire and forget, eventual consistency

### 3. **Layered Architecture**
- Separation of concerns
- Easy to test and maintain
- Clear responsibilities

### 4. **Dependency Injection**
- Loose coupling
- Easy to mock for testing
- Spring manages object lifecycle

### 5. **Containerization**
- Consistent environments
- Easy deployment
- Scalability

---

## 🚀 Running the Service

### Prerequisites
- Java 21
- Maven 3.9+
- Docker (optional)
- PostgreSQL
- Kafka

### Local Development

```bash
# 1. Start PostgreSQL and Kafka
docker-compose up -d postgres kafka

# 2. Run the service
./mvnw spring-boot:run

# 3. Access the API
curl http://localhost:4000/api/patients
```

### Docker Deployment

```bash
# Build image
docker build -t patient-service:latest .

# Run container
docker run -p 4000:4000 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host:5432/patientdb \
  -e SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
  patient-service:latest
```

---

## 📚 Further Reading

- **Spring Boot**: https://spring.io/projects/spring-boot
- **JPA/Hibernate**: https://hibernate.org/orm/documentation
- **Apache Kafka**: https://kafka.apache.org/documentation
- **gRPC**: https://grpc.io/docs
- **Protocol Buffers**: https://protobuf.dev
- **Docker**: https://docs.docker.com
- **Maven**: https://maven.apache.org/guides

---

**End of Patient Service Understanding Document**
```

**Benefits:**
- Loose coupling
- Easy testing (can inject mock objects)
- Better code organization


