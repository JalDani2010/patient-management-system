# Billing Service - Complete Technical Understanding Guide

## 📚 Table of Contents
1. [Overview](#overview)
2. [Folder Structure](#folder-structure)
3. [gRPC Server Implementation](#grpc-server-implementation)
4. [@GrpcService Annotation](#grpcservice-annotation)
5. [StreamObserver Pattern](#streamobserver-pattern)
6. [Extending ImplBase Classes](#extending-implbase-classes)
7. [gRPC Spring Boot Starter](#grpc-spring-boot-starter)
8. [Dual Port Architecture](#dual-port-architecture)
9. [Client vs Server Comparison](#client-vs-server-comparison)
10. [Complete Request Flow](#complete-request-flow)

---

## 🎯 Overview

**Billing Service** is a microservice that provides billing account management via **gRPC Server**. It:
- Exposes gRPC endpoints for other services to call
- Creates billing accounts for patients
- Runs on **two ports**: HTTP (4001) and gRPC (9001)
- Acts as the **SERVER** side of gRPC communication

**Key Difference from Previous Services:**
- **Patient Service**: Has gRPC **CLIENT** (calls billing service)
- **Auth Service**: Has REST API only (no gRPC)
- **Billing Service**: Has gRPC **SERVER** (receives calls from patient service)

---

## 📁 Folder Structure

```
billing-service/
├── src/
│   ├── main/
│   │   ├── java/com/pm/billingservice/
│   │   │   ├── BillingServiceApplication.java    # Main entry point
│   │   │   └── grpc/
│   │   │       └── BillingGrpcService.java       # ⭐ gRPC SERVER implementation
│   │   ├── proto/
│   │   │   └── billing_service.proto             # gRPC contract (same as patient-service)
│   │   └── resources/
│   │       └── application.properties            # Dual port configuration
│   └── test/
├── Dockerfile                                     # Exposes both ports (4001, 9001)
└── pom.xml                                        # gRPC server dependencies
```

**Key Observation:**
- Very simple structure - only ONE Java class for business logic
- Focus is on gRPC server implementation
- No database, no Kafka, no REST controllers

---

## 🌐 gRPC Server Implementation

### What is a gRPC Server?

A **gRPC Server** is a service that:
- **Listens** for incoming gRPC requests from clients
- **Implements** the methods defined in `.proto` files
- **Responds** to clients with structured data
- Uses **HTTP/2** protocol for efficient communication

**Real-World Analogy:**
- **gRPC Client** = Customer calling a restaurant to order food
- **gRPC Server** = Restaurant receiving the call and preparing the order
- **Proto file** = Menu that both customer and restaurant agree on

### Patient Service (Client) vs Billing Service (Server)

| Aspect | Patient Service (CLIENT) | Billing Service (SERVER) |
|--------|--------------------------|--------------------------|
| **Role** | Calls other services | Receives calls from other services |
| **Class** | `BillingServiceGrpcClient` | `BillingGrpcService` |
| **Extends** | Nothing | `BillingServiceImplBase` |
| **Annotation** | `@Service` | `@GrpcService` |
| **Method** | Calls `blockingStub.createBillingAccount()` | Implements `createBillingAccount()` |
| **Port** | Connects to 9001 | Listens on 9001 |
| **Dependency** | `grpc-client` library | `grpc-spring-boot-starter` |

---

## 🏷️ @GrpcService Annotation

### What is @GrpcService?

`@GrpcService` is a **Spring annotation** that marks a class as a gRPC service implementation. It:
- Automatically registers the service with the gRPC server
- Makes the service available on the configured gRPC port
- Handles lifecycle management (startup, shutdown)
- Integrates with Spring's dependency injection

### How It Works

```java
@GrpcService  // ⭐ This annotation does the magic
public class BillingGrpcService extends BillingServiceImplBase {
    // Your implementation here
}
```

**What happens behind the scenes:**
1. Spring Boot scans for `@GrpcService` annotations at startup
2. Creates a gRPC server instance
3. Registers this service with the server
4. Starts listening on `grpc.server.port` (9001)
5. Routes incoming requests to the appropriate method

### Comparison with Other Annotations

| Annotation | Purpose | Used In |
|------------|---------|---------|
| `@RestController` | Exposes REST API endpoints | Auth Service, Patient Service |
| `@Service` | Business logic component | All services |
| `@Repository` | Database access | Patient Service, Auth Service |
| `@GrpcService` | **gRPC server endpoint** | **Billing Service** |

**Key Point:** `@GrpcService` is like `@RestController` but for gRPC instead of REST.

---

## 🔄 StreamObserver Pattern

### What is StreamObserver?

`StreamObserver<T>` is a **callback interface** used in gRPC to send responses back to the client. It's part of the **reactive/asynchronous** programming model.

**Think of it as:**
- A **messenger** that delivers your response to the client
- A **callback** that you use to send data back
- A **stream** that can send one or multiple responses

### The Three Key Methods

```java
public void createBillingAccount(
    BillingRequest request,
    StreamObserver<BillingResponse> responseObserver  // ⭐ The messenger
) {
    // 1. Process the request
    BillingResponse response = BillingResponse.newBuilder()
        .setAccountId("123456")
        .setStatus("ACTIVE")
        .build();

    // 2. Send response to client
    responseObserver.onNext(response);  // ⭐ "Here's your data"

    // 3. Signal completion
    responseObserver.onCompleted();     // ⭐ "I'm done, no more data"
}
```

#### **StreamObserver Methods Explained**

| Method | Purpose | When to Use |
|--------|---------|-------------|
| `onNext(T value)` | Send a response item to the client | Every time you have data to send |
| `onCompleted()` | Signal that you're done sending | After sending all responses |
| `onError(Throwable t)` | Send an error to the client | When something goes wrong |

### Why Use StreamObserver?

**Traditional Method (Synchronous):**
```java
// ❌ This is NOT how gRPC works
public BillingResponse createBillingAccount(BillingRequest request) {
    return response;  // Direct return
}
```

**gRPC Method (Asynchronous with StreamObserver):**
```java
// ✅ This is how gRPC works
public void createBillingAccount(
    BillingRequest request,
    StreamObserver<BillingResponse> responseObserver
) {
    responseObserver.onNext(response);  // Send via observer
    responseObserver.onCompleted();     // Signal completion
}
```

**Benefits:**
1. **Streaming Support**: Can send multiple responses (server streaming)
2. **Asynchronous**: Non-blocking, better performance
3. **Error Handling**: Can send errors via `onError()`
4. **Flexibility**: Supports unary, streaming, and bidirectional communication

### Types of gRPC Communication

| Type | Client Sends | Server Sends | Example |
|------|--------------|--------------|---------|
| **Unary** (our case) | 1 request | 1 response | Create billing account |
| **Server Streaming** | 1 request | Multiple responses | Get transaction history |
| **Client Streaming** | Multiple requests | 1 response | Upload multiple invoices |
| **Bidirectional** | Multiple requests | Multiple responses | Real-time chat |

**Our billing service uses Unary RPC** (simplest form):
- Client sends 1 request
- Server sends 1 response via `onNext()`
- Server calls `onCompleted()`

### Error Handling with StreamObserver

```java
@Override
public void createBillingAccount(
    BillingRequest request,
    StreamObserver<BillingResponse> responseObserver
) {
    try {
        // Validate input
        if (request.getPatientId().isEmpty()) {
            responseObserver.onError(
                Status.INVALID_ARGUMENT
                    .withDescription("Patient ID is required")
                    .asRuntimeException()
            );
            return;  // Don't call onCompleted() after onError()
        }

        // Process request
        BillingResponse response = BillingResponse.newBuilder()
            .setAccountId("123456")
            .setStatus("ACTIVE")
            .build();

        // Send success response
        responseObserver.onNext(response);
        responseObserver.onCompleted();

    } catch (Exception e) {
        // Send error response
        responseObserver.onError(
            Status.INTERNAL
                .withDescription("Failed to create billing account: " + e.getMessage())
                .asRuntimeException()
        );
    }
}
```

**Important Rules:**
1. **Never call `onCompleted()` after `onError()`** - Choose one
2. **Always call either `onCompleted()` or `onError()`** - Don't leave hanging
3. **Call `onNext()` before `onCompleted()`** - Send data first, then signal done

---

## 🧬 Extending ImplBase Classes

### What is ImplBase?

`BillingServiceImplBase` is a **generated abstract class** created by the Protocol Buffer compiler from your `.proto` file.

**Generation Process:**
```
billing_service.proto
        ↓
   protoc compiler
        ↓
BillingServiceGrpc.java (contains ImplBase)
        ↓
Your code extends ImplBase
```

### The Generated Code Structure

When you compile `billing_service.proto`, the compiler generates:

```java
// Generated by protoc compiler
public final class BillingServiceGrpc {

    // ⭐ This is what you extend
    public static abstract class BillingServiceImplBase implements BindableService {

        // Default implementation (throws UNIMPLEMENTED error)
        public void createBillingAccount(
            BillingRequest request,
            StreamObserver<BillingResponse> responseObserver
        ) {
            asyncUnimplementedUnaryCall(METHOD_CREATE_BILLING_ACCOUNT, responseObserver);
        }

        @Override
        public final ServerServiceDefinition bindService() {
            // Registers your methods with gRPC server
        }
    }

    // Client stub (used by patient-service)
    public static final class BillingServiceBlockingStub { ... }

    // Async client stub
    public static final class BillingServiceStub { ... }
}
```

### Your Implementation

```java
@GrpcService
public class BillingGrpcService extends BillingServiceImplBase {

    @Override  // ⭐ Override the default implementation
    public void createBillingAccount(
        BillingRequest request,
        StreamObserver<BillingResponse> responseObserver
    ) {
        // Your custom logic here
        log.info("Request received: {}", request.toString());

        BillingResponse response = BillingResponse.newBuilder()
            .setAccountId("123456")
            .setStatus("ACTIVE")
            .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
```

### Why Extend ImplBase?

| Benefit | Explanation |
|---------|-------------|
| **Type Safety** | Method signatures match proto definition exactly |
| **Auto-completion** | IDE knows what methods to implement |
| **Compile-time Checks** | Errors if proto changes and code doesn't match |
| **Service Registration** | `bindService()` method handles gRPC registration |
| **Default Implementations** | Unimplemented methods return proper gRPC errors |

### Comparison: Client vs Server Generated Code

**Patient Service (Client) uses:**
```java
BillingServiceGrpc.BillingServiceBlockingStub blockingStub;
// Calls methods: blockingStub.createBillingAccount(request)
```

**Billing Service (Server) uses:**
```java
class BillingGrpcService extends BillingServiceGrpc.BillingServiceImplBase
// Implements methods: createBillingAccount(request, responseObserver)
```

**Same proto file generates BOTH client and server code!**

---

## 🚀 gRPC Spring Boot Starter

### What is grpc-spring-boot-starter?

`grpc-spring-boot-starter` is a **third-party library** (by `net.devh`) that integrates gRPC with Spring Boot. It provides:
- Auto-configuration for gRPC server
- `@GrpcService` annotation
- Automatic service discovery and registration
- Configuration via `application.properties`
- Health checks and metrics

### Dependency in pom.xml

```xml
<dependency>
    <groupId>net.devh</groupId>
    <artifactId>grpc-spring-boot-starter</artifactId>
    <version>3.1.0.RELEASE</version>
</dependency>
```

**This single dependency provides:**
- gRPC server infrastructure
- Spring integration
- Configuration management
- Lifecycle management


### Without grpc-spring-boot-starter (Manual Setup)

If you didn't use this library, you'd have to write:

```java
// ❌ Manual gRPC server setup (complex!)
public class ManualGrpcServer {
    public static void main(String[] args) throws IOException, InterruptedException {
        Server server = ServerBuilder.forPort(9001)
            .addService(new BillingGrpcService())
            .build()
            .start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdown();
        }));

        server.awaitTermination();
    }
}
```

### With grpc-spring-boot-starter (Automatic!)

```java
// ✅ Just add annotation - everything else is automatic!
@GrpcService
public class BillingGrpcService extends BillingServiceImplBase {
    // That's it! Server starts automatically
}
```

### Configuration in application.properties

```properties
spring.application.name=billing-service

# HTTP port (for health checks, metrics, etc.)
server.port=4001

# gRPC port (for gRPC communication)
grpc.server.port=9001
```

**Key Configuration Options:**

| Property | Default | Purpose |
|----------|---------|---------|
| `grpc.server.port` | 9090 | Port for gRPC server |
| `grpc.server.address` | 0.0.0.0 | Bind address |
| `grpc.server.max-inbound-message-size` | 4MB | Max request size |
| `grpc.server.enable-reflection` | false | Enable gRPC reflection (for testing) |

### How It Works

```
Application Startup
        ↓
Spring Boot scans for @GrpcService
        ↓
grpc-spring-boot-starter creates GrpcServerLifecycle
        ↓
Registers all @GrpcService beans
        ↓
Starts gRPC server on grpc.server.port
        ↓
Server listens for incoming requests
        ↓
Routes requests to appropriate @GrpcService methods
```

### Comparison: REST vs gRPC in Spring Boot

| Aspect | REST (Spring Web) | gRPC (Spring Boot Starter) |
|--------|-------------------|----------------------------|
| **Annotation** | `@RestController` | `@GrpcService` |
| **Port Config** | `server.port` | `grpc.server.port` |
| **Protocol** | HTTP/1.1 | HTTP/2 |
| **Data Format** | JSON | Protocol Buffers |
| **Auto-config** | `spring-boot-starter-web` | `grpc-spring-boot-starter` |

---

## 🔌 Dual Port Architecture

### Why Two Ports?

Billing service runs on **two different ports**:
- **Port 4001** (HTTP): For REST endpoints, health checks, metrics
- **Port 9001** (gRPC): For gRPC communication with other services

**Real-World Analogy:**
- Port 4001 = Front door (for humans, monitoring tools)
- Port 9001 = Service entrance (for other microservices)

### Port Configuration

**application.properties:**
```properties
server.port=4001        # HTTP/REST port
grpc.server.port=9001   # gRPC port
```

**Dockerfile:**
```dockerfile
EXPOSE 4001  # HTTP port
EXPOSE 9001  # gRPC port
```

### What Runs on Each Port?

#### Port 4001 (HTTP) - Spring Boot Web Server
```
http://localhost:4001/
├── /actuator/health     # Health check endpoint
├── /actuator/metrics    # Metrics endpoint
└── /actuator/info       # Application info
```

**Used by:**
- Load balancers (health checks)
- Monitoring systems (Prometheus, Grafana)
- Kubernetes liveness/readiness probes
- Developers (debugging)

#### Port 9001 (gRPC) - gRPC Server
```
grpc://localhost:9001/
└── billing.BillingService/CreateBillingAccount  # gRPC method
```

**Used by:**
- Patient Service (creates billing accounts)
- Other microservices (future integrations)
- gRPC clients

### How They Work Together

```
┌─────────────────────────────────────────────────────────┐
│           Billing Service Container                     │
│                                                         │
│  ┌─────────────────────┐  ┌─────────────────────────┐ │
│  │  Spring Boot Web    │  │   gRPC Server           │ │
│  │  (Port 4001)        │  │   (Port 9001)           │ │
│  │                     │  │                         │ │
│  │  - Health checks    │  │  - BillingGrpcService   │ │
│  │  - Metrics          │  │  - StreamObserver       │ │
│  │  - Actuator         │  │  - Proto messages       │ │
│  └─────────────────────┘  └─────────────────────────┘ │
│           ↑                         ↑                   │
└───────────┼─────────────────────────┼───────────────────┘
            │                         │
            │                         │
    ┌───────┴────────┐       ┌────────┴─────────┐
    │  Load Balancer │       │  Patient Service │
    │  Monitoring    │       │  (gRPC Client)   │
    └────────────────┘       └──────────────────┘
```

### Benefits of Dual Port Architecture

| Benefit | Explanation |
|---------|-------------|
| **Separation of Concerns** | HTTP for ops, gRPC for business logic |
| **Security** | Can firewall ports differently |
| **Performance** | gRPC doesn't compete with health checks |
| **Flexibility** | Can disable HTTP if not needed |
| **Monitoring** | Easy to monitor without gRPC knowledge |

### Comparison with Other Services

| Service | HTTP Port | gRPC Port | Purpose |
|---------|-----------|-----------|---------|
| **Patient Service** | 4000 | - | REST API + gRPC client |
| **Auth Service** | 4005 | - | REST API only |
| **Billing Service** | 4001 | 9001 | REST (health) + gRPC server |
| **API Gateway** | 4004 | - | REST API gateway |

**Key Observation:** Only billing service has a gRPC server port!

---

## 🔄 Client vs Server Comparison

### Side-by-Side Code Comparison

#### Patient Service (gRPC CLIENT)

**File:** `patient-service/src/main/java/com/pm/patient_service/grpc/BillingServiceGrpcClient.java`

```java
@Service  // ⭐ Regular Spring service
public class BillingServiceGrpcClient {

    private final BillingServiceBlockingStub blockingStub;  // ⭐ Client stub

    public BillingServiceGrpcClient(
        @Value("${billing.service.address:localhost}") String serverAddress,
        @Value("${billing.service.port:9001}") int port
    ) {
        // ⭐ Create channel to connect to server
        ManagedChannel channel = ManagedChannelBuilder
            .forAddress(serverAddress, port)
            .usePlaintext()
            .build();

        // ⭐ Create blocking stub for synchronous calls
        this.blockingStub = BillingServiceGrpc.newBlockingStub(channel);
    }

    // ⭐ Method that CALLS the server
    public BillingResponse createBillingAccount(
        String patientId,
        String name,
        String email
    ) {
        BillingRequest request = BillingRequest.newBuilder()
            .setPatientId(patientId)
            .setName(name)
            .setEmail(email)
            .build();

        // ⭐ Call server and get response
        return blockingStub.createBillingAccount(request);
    }
}
```

#### Billing Service (gRPC SERVER)

**File:** `billing-service/src/main/java/com/pm/billingservice/grpc/BillingGrpcService.java`

```java
@GrpcService  // ⭐ gRPC service annotation
public class BillingGrpcService extends BillingServiceImplBase {  // ⭐ Extends ImplBase

    private static final Logger log = LoggerFactory.getLogger(BillingGrpcService.class);

    // ⭐ Method that RECEIVES calls from clients
    @Override
    public void createBillingAccount(
        BillingRequest request,  // ⭐ Receives request
        StreamObserver<BillingResponse> responseObserver  // ⭐ Sends response
    ) {
        log.info("createBillingAccount request received: {}", request.toString());

        // ⭐ Process the request
        BillingResponse response = BillingResponse.newBuilder()
            .setAccountId("123456")
            .setStatus("ACTIVE")
            .build();

        // ⭐ Send response back to client
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
```


### Key Differences Table

| Aspect | Patient Service (CLIENT) | Billing Service (SERVER) |
|--------|--------------------------|--------------------------|
| **Annotation** | `@Service` | `@GrpcService` |
| **Extends** | Nothing | `BillingServiceImplBase` |
| **Uses** | `BillingServiceBlockingStub` | `StreamObserver<T>` |
| **Method Type** | Regular method with return | Override with void return |
| **Creates** | `ManagedChannel` to connect | Nothing (server listens) |
| **Dependency** | `grpc-client` | `grpc-spring-boot-starter` |
| **Configuration** | Server address & port | Server port only |
| **Role** | Initiates requests | Responds to requests |

### Communication Flow

```
┌──────────────────────┐                    ┌──────────────────────┐
│  Patient Service     │                    │  Billing Service     │
│  (CLIENT)            │                    │  (SERVER)            │
│                      │                    │                      │
│  BillingServiceGrpc  │                    │  BillingGrpcService  │
│  Client.java         │                    │  .java               │
│                      │                    │                      │
│  1. Build request    │                    │                      │
│     BillingRequest   │                    │                      │
│                      │                    │                      │
│  2. Call server      │  ─────────────>    │  3. Receive request  │
│     blockingStub     │   gRPC over HTTP/2 │     (request param)  │
│     .createBilling   │                    │                      │
│     Account()        │                    │  4. Process request  │
│                      │                    │     Build response   │
│                      │                    │                      │
│  6. Receive response │  <─────────────    │  5. Send response    │
│     BillingResponse  │                    │     responseObserver │
│                      │                    │     .onNext()        │
│  7. Return to caller │                    │     .onCompleted()   │
│                      │                    │                      │
└──────────────────────┘                    └──────────────────────┘
```

### When to Use Client vs Server

**Use gRPC Client when:**
- Your service needs to call another service
- You're consuming an external gRPC API
- You need to make requests to a gRPC server

**Use gRPC Server when:**
- Your service provides functionality to other services
- You want to expose an API for other microservices
- You need high-performance inter-service communication

**In our system:**
- Patient Service = Client (needs billing functionality)
- Billing Service = Server (provides billing functionality)

---

## 🔄 Complete Request Flow

### End-to-End Flow: Creating a Patient

```
┌─────────────┐
│   User      │
└──────┬──────┘
       │ POST /patients
       │ { name, email, phone, address }
       ↓
┌──────────────────────────────────────────────────────────┐
│              Patient Service (Port 4000)                 │
│                                                          │
│  1. PatientController receives REST request             │
│  2. PatientService.createPatient()                      │
│  3. Save patient to PostgreSQL                          │
│  4. ⭐ Call BillingServiceGrpcClient                     │
│     billingClient.createBillingAccount(...)             │
└──────┬───────────────────────────────────────────────────┘
       │
       │ gRPC Request over HTTP/2
       │ BillingRequest { patientId, name, email }
       ↓
┌──────────────────────────────────────────────────────────┐
│              Billing Service (Port 9001)                 │
│                                                          │
│  5. ⭐ BillingGrpcService.createBillingAccount()         │
│     - Receives BillingRequest                           │
│     - Processes request                                 │
│     - Builds BillingResponse                            │
│     - responseObserver.onNext(response)                 │
│     - responseObserver.onCompleted()                    │
└──────┬───────────────────────────────────────────────────┘
       │
       │ gRPC Response
       │ BillingResponse { accountId, status }
       ↓
┌──────────────────────────────────────────────────────────┐
│              Patient Service                             │
│                                                          │
│  6. Receive BillingResponse                             │
│  7. Publish Kafka event                                 │
│  8. Return PatientResponseDTO to user                   │
└──────┬───────────────────────────────────────────────────┘
       │
       │ HTTP Response
       │ { id, name, email, ... }
       ↓
┌─────────────┐
│   User      │
└─────────────┘
```

### Detailed Step-by-Step

**Step 1-3: Patient Service (REST Layer)**
```java
@PostMapping
public ResponseEntity<PatientResponseDTO> createPatient(@RequestBody PatientRequestDTO dto) {
    Patient patient = patientService.createPatient(dto);
    return ResponseEntity.status(201).body(PatientMapper.mapToDTO(patient));
}
```

**Step 4: Patient Service (gRPC Client Call)**
```java
// Inside PatientService.createPatient()
BillingResponse billingResponse = billingServiceGrpcClient.createBillingAccount(
    patient.getId().toString(),
    patient.getName(),
    patient.getEmail()
);
log.info("Billing account created: {}", billingResponse.getAccountId());
```

**Step 5: Billing Service (gRPC Server Processing)**
```java
@Override
public void createBillingAccount(
    BillingRequest request,
    StreamObserver<BillingResponse> responseObserver
) {
    log.info("Request received: {}", request.toString());

    // In real implementation, would:
    // - Validate request
    // - Create billing account in database
    // - Generate unique account ID

    BillingResponse response = BillingResponse.newBuilder()
        .setAccountId("123456")  // Generated ID
        .setStatus("ACTIVE")
        .build();

    responseObserver.onNext(response);
    responseObserver.onCompleted();
}
```

**Step 6-8: Patient Service (Continue Processing)**
```java
// After gRPC call returns
kafkaProducer.sendEvent(patient);  // Publish to Kafka
return PatientMapper.mapToDTO(patient);  // Return to controller
```

---

## 🎓 Key Learning Points

### 1. **gRPC Server vs Client**

**Server (Billing Service):**
- Extends `ImplBase`
- Uses `@GrpcService`
- Implements methods with `StreamObserver`
- Listens on a port
- Responds to requests

**Client (Patient Service):**
- Uses `BlockingStub` or `AsyncStub`
- Uses `@Service`
- Calls methods that return responses
- Connects to a server
- Initiates requests

### 2. **StreamObserver Pattern**

- **Asynchronous callback** mechanism
- Supports streaming (one or multiple responses)
- Three methods: `onNext()`, `onCompleted()`, `onError()`
- More flexible than traditional return values

### 3. **grpc-spring-boot-starter Magic**

- Automatically starts gRPC server
- Scans for `@GrpcService` annotations
- Configures via `application.properties`
- Handles lifecycle management
- No manual server setup needed

### 4. **Dual Port Architecture**

- HTTP port for monitoring/health checks
- gRPC port for inter-service communication
- Separation of concerns
- Better security and performance

### 5. **Proto Code Generation**

- Same `.proto` file generates both client and server code
- `ImplBase` for server implementation
- `Stub` classes for client calls
- Type-safe communication

---

## 🚀 Running the Service

### Prerequisites
- Java 21
- Maven 3.9+
- No database required (simple implementation)

### Local Development

```bash
# 1. Navigate to billing-service
cd billing-service

# 2. Build the project (generates proto classes)
./mvnw clean install

# 3. Run the service
./mvnw spring-boot:run

# 4. Service starts on two ports:
# - HTTP: http://localhost:4001
# - gRPC: grpc://localhost:9001
```

### Testing with gRPC Client

**Option 1: Use Patient Service**
```bash
# Start billing service first
cd billing-service
./mvnw spring-boot:run

# In another terminal, start patient service
cd patient-service
./mvnw spring-boot:run

# Create a patient (triggers gRPC call)
curl -X POST http://localhost:4000/patients \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "email": "john@example.com",
    "phone": "1234567890",
    "address": "123 Main St"
  }'

# Check billing service logs for:
# "createBillingAccount request received: ..."
```

**Option 2: Use grpcurl (command-line tool)**
```bash
# Install grpcurl
brew install grpcurl  # macOS
# or download from https://github.com/fullstorydev/grpcurl

# Enable reflection in application.properties
grpc.server.enable-reflection=true

# List services
grpcurl -plaintext localhost:9001 list

# Call the method
grpcurl -plaintext -d '{
  "patientId": "123",
  "name": "John Doe",
  "email": "john@example.com"
}' localhost:9001 billing.BillingService/CreateBillingAccount
```

**Option 3: Use IntelliJ HTTP Client**
```http
GRPC localhost:9001/billing.BillingService/CreateBillingAccount

{
  "patientId": "123e4567-e89b-12d3-a456-426614174000",
  "name": "John Doe",
  "email": "john.doe@example.com"
}
```

---

## 📚 Key Dependencies

### gRPC Core Libraries

```xml
<!-- gRPC runtime with Netty -->
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-netty-shaded</artifactId>
    <version>1.69.0</version>
</dependency>

<!-- Protocol Buffers support -->
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-protobuf</artifactId>
    <version>1.69.0</version>
</dependency>

<!-- gRPC stub generation -->
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-stub</artifactId>
    <version>1.69.0</version>
</dependency>
```

### Spring Boot Integration

```xml
<!-- ⭐ The key dependency for gRPC server -->
<dependency>
    <groupId>net.devh</groupId>
    <artifactId>grpc-spring-boot-starter</artifactId>
    <version>3.1.0.RELEASE</version>
</dependency>
```

### Build Plugins

```xml
<!-- Protocol Buffer compiler plugin -->
<plugin>
    <groupId>org.xolstice.maven.plugins</groupId>
    <artifactId>protobuf-maven-plugin</artifactId>
    <version>0.6.1</version>
    <configuration>
        <protocArtifact>com.google.protobuf:protoc:3.25.5:exe:${os.detected.classifier}</protocArtifact>
        <pluginId>grpc-java</pluginId>
        <pluginArtifact>io.grpc:protoc-gen-grpc-java:1.68.1:exe:${os.detected.classifier}</pluginArtifact>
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

---

## 🔗 Integration with Other Services

### Patient Service Integration
- **Calls** billing service via gRPC client
- **When**: After creating a new patient
- **Purpose**: Create corresponding billing account
- **Protocol**: gRPC (synchronous)

### Future Integrations
- **API Gateway**: Could route gRPC requests (with gRPC-Web)
- **Analytics Service**: Could call billing service for billing analytics
- **Notification Service**: Could be notified of billing events

---

## 📊 Comparison Summary

### Billing Service vs Other Services

| Feature | Patient Service | Auth Service | Billing Service |
|---------|----------------|--------------|-----------------|
| **REST API** | ✅ Yes | ✅ Yes | ❌ No |
| **gRPC Client** | ✅ Yes | ❌ No | ❌ No |
| **gRPC Server** | ❌ No | ❌ No | ✅ Yes |
| **Database** | ✅ PostgreSQL | ✅ PostgreSQL | ❌ No |
| **Kafka Producer** | ✅ Yes | ❌ No | ❌ No |
| **Kafka Consumer** | ❌ No | ❌ No | ❌ No |
| **HTTP Port** | 4000 | 4005 | 4001 |
| **gRPC Port** | - | - | 9001 |
| **Main Purpose** | Business logic | Security | gRPC service |

---

**End of Billing Service Understanding Document**


