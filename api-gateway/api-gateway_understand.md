# API Gateway - Complete Technical Understanding Guide

## 📚 Table of Contents
1. [Overview](#overview)
2. [Folder Structure](#folder-structure)
3. [What is an API Gateway?](#what-is-an-api-gateway)
4. [Spring Cloud Gateway](#spring-cloud-gateway)
5. [Reactive Programming (WebFlux)](#reactive-programming-webflux)
6. [Route Configuration](#route-configuration)
7. [Gateway Filters](#gateway-filters)
8. [JWT Validation Filter](#jwt-validation-filter)
9. [WebClient for HTTP Calls](#webclient-for-http-calls)
10. [Complete Request Flow](#complete-request-flow)

---

## 🎯 Overview

**API Gateway** is the single entry point for all client requests in the microservices architecture. It:
- Routes requests to appropriate backend services
- Validates JWT tokens before forwarding requests
- Provides centralized authentication/authorization
- Runs on port **4004**
- Uses **Spring Cloud Gateway** (reactive, non-blocking)
- Built on **Spring WebFlux** (reactive programming)

**Key Difference from Previous Services:**
- **Patient/Auth/Billing Services**: Traditional Spring MVC (blocking I/O)
- **Analytic Service**: Kafka consumer (event-driven)
- **API Gateway**: Spring WebFlux (reactive, non-blocking I/O)

---

## 📁 Folder Structure

```
api-gateway/
├── src/
│   ├── main/
│   │   ├── java/com/pm/apigateway/
│   │   │   ├── ApiGatewayApplication.java        # Main entry point
│   │   │   ├── GatewayConfig.java                # ⭐ Route configuration
│   │   │   ├── filter/
│   │   │   │   └── JwtValidationGatewayFilterFactory.java  # ⭐ JWT validation
│   │   │   └── exception/
│   │   │       └── JwtValidationException.java   # Error handling
│   │   └── resources/
│   │       ├── application.yml                    # ⭐ Route definitions
│   │       └── application-prod.yml               # Production config
│   └── test/
├── Dockerfile                                      # Container definition
└── pom.xml                                         # Spring Cloud Gateway dependency
```

**Key Observation:**
- Very simple structure - only 3 Java classes
- Most configuration is in YAML files
- No database, no JPA, no Kafka
- Focus is on routing and filtering

---

## 🌐 What is an API Gateway?

### Definition

An **API Gateway** is a server that acts as an entry point for all client requests. It's like a receptionist in a building.

**Real-World Analogy:**
```
Client = Visitor to a building
API Gateway = Receptionist at front desk
Backend Services = Different departments (HR, Finance, IT)

Visitor asks receptionist → Receptionist directs to correct department
Client calls gateway → Gateway routes to correct service
```

### Why Use an API Gateway?

| Problem Without Gateway | Solution With Gateway |
|-------------------------|----------------------|
| Clients need to know all service URLs | Single entry point (gateway URL) |
| Each service validates JWT separately | Centralized JWT validation |
| CORS configured in every service | Centralized CORS configuration |
| Hard to change service URLs | Change only gateway configuration |
| No centralized logging/monitoring | Gateway logs all requests |
| Security scattered across services | Centralized security policies |

### Gateway Pattern

```
┌─────────────────────────────────────────────────────────────┐
│                         Clients                             │
│  (Web App, Mobile App, Third-party APIs)                    │
└────────────────────────┬────────────────────────────────────┘
                         │
                         │ All requests go through gateway
                         ↓
┌─────────────────────────────────────────────────────────────┐
│                    API Gateway (4004)                       │
│  • Routes requests                                          │
│  • Validates JWT tokens                                     │
│  • Handles CORS                                             │
│  • Load balancing                                           │
└────┬──────────┬──────────┬──────────────────────────────────┘
     │          │          │
     ↓          ↓          ↓
┌─────────┐ ┌─────────┐ ┌─────────┐
│ Patient │ │  Auth   │ │ Billing │
│ Service │ │ Service │ │ Service │
│  (4000) │ │ (4005)  │ │ (4001)  │
└─────────┘ └─────────┘ └─────────┘
```

### Gateway Responsibilities

1. **Routing** - Forward requests to correct service
2. **Authentication** - Validate JWT tokens
3. **Authorization** - Check user permissions
4. **Load Balancing** - Distribute load across instances
5. **Rate Limiting** - Prevent abuse
6. **Caching** - Cache responses
7. **Logging** - Log all requests
8. **Transformation** - Modify requests/responses

**In our system:** Gateway handles routing and JWT validation.

---

## 🌱 Spring Cloud Gateway

### What is Spring Cloud Gateway?

**Spring Cloud Gateway** is a library for building API gateways on top of Spring WebFlux. It provides:
- Declarative route configuration
- Built-in filters (StripPrefix, RewritePath, etc.)
- Custom filter support
- Reactive, non-blocking architecture
- High performance and scalability

### Key Components

| Component | Purpose | Example |
|-----------|---------|---------|
| **Route** | Defines where to send requests | `/auth/**` → Auth Service |
| **Predicate** | Condition to match requests | `Path=/auth/**` |
| **Filter** | Modifies request/response | JWT validation, strip prefix |
| **URI** | Destination service URL | `http://auth-service:4005` |



**How it works:**
1. Request comes in: `GET /auth/login`
2. Matches predicate: `Path=/auth/**` ✅
3. Applies filter: `StripPrefix=1` → removes `/auth`
4. Forwards to: `http://auth-service:4005/login`

#### Method 2: Java Configuration (GatewayConfig.java)

```java
@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            .route("auth-service-route", r -> r
                .path("/auth/**")
                .filters(f -> f.stripPrefix(1))
                .uri("http://auth-service:4005"))
            .build();
    }
}
```

**Same functionality, different syntax!**

### Our Routes

#### Route 1: Auth Service (No JWT validation)

```yaml
- id: auth-service-route
  uri: http://auth-service:4005
  predicates:
    - Path=/auth/**
  filters:
    - StripPrefix=1
```

**Example:**
```
Client Request:  POST /auth/login
Gateway matches: /auth/** ✅
Strip prefix:    /login
Forward to:      http://auth-service:4005/login
```

**Why no JWT validation?** Login/signup don't need authentication!

#### Route 2: Patient Service (WITH JWT validation)

```yaml
- id: patient-service-route
  uri: http://patient-service:4000
  predicates:
    - Path=/api/patients/**
  filters:
    - StripPrefix=1
    - JwtValidation  # ⭐ Custom filter
```

**Example:**
```
Client Request:  GET /api/patients/1
                 Header: Authorization: Bearer <token>
Gateway matches: /api/patients/** ✅
Validate JWT:    Call auth-service to validate token
Strip prefix:    /patients/1
Forward to:      http://patient-service:4000/patients/1
```

**Why JWT validation?** Patient data is protected!

#### Route 3: API Docs (Path rewriting)

```yaml
- id: api-docs-patient-route
  uri: http://patient-service:4000
  predicates:
    - Path=/api-docs/patients/**
  filters:
    - RewritePath=/api-docs/patients,/v3/api-docs
```

**Example:**
```
Client Request:  GET /api-docs/patients
Rewrite path:    /v3/api-docs
Forward to:      http://patient-service:4000/v3/api-docs
```

**Purpose:** Expose OpenAPI documentation through gateway.

### Route Predicates

**Predicates** are conditions that must be true for a route to match.

| Predicate | Example | Matches |
|-----------|---------|---------|
| `Path` | `/auth/**` | Any path starting with /auth |
| `Method` | `GET` | Only GET requests |
| `Header` | `X-Request-Id` | Requests with specific header |
| `Query` | `?foo=bar` | Requests with query parameter |
| `Host` | `*.example.com` | Requests to specific host |
| `Before/After` | `2024-01-01` | Time-based routing |

**Multiple predicates = AND condition**
```yaml
predicates:
  - Path=/api/**
  - Method=GET
  - Header=X-Request-Id
# All three must match!
```

### Built-in Filters

| Filter | Purpose | Example |
|--------|---------|---------|
| `StripPrefix` | Remove path segments | `/auth/login` → `/login` |
| `RewritePath` | Change path | `/old` → `/new` |
| `AddRequestHeader` | Add header | `X-Request-Source: Gateway` |
| `AddResponseHeader` | Add response header | `X-Response-Time: 100ms` |
| `SetStatus` | Change status code | 200 → 201 |
| `Retry` | Retry failed requests | Retry 3 times |
| `CircuitBreaker` | Fail fast pattern | Fallback on error |

---

## 🔧 Gateway Filters

### What are Gateway Filters?

**Gateway Filters** are components that modify requests or responses as they pass through the gateway.

**Filter Chain:**
```
Client Request
    ↓
[Pre-Filter 1] → Modify request
    ↓
[Pre-Filter 2] → Validate JWT
    ↓
Forward to Backend Service
    ↓
Backend Response
    ↓
[Post-Filter 1] → Add headers
    ↓
[Post-Filter 2] → Log response
    ↓
Client Response
```

### Filter Types

#### 1. Built-in Filters (Provided by Spring Cloud Gateway)

**StripPrefix:**
```yaml
filters:
  - StripPrefix=1  # Remove first path segment
```

**Example:**
- `/auth/login` → `/login`
- `/api/patients/1` → `/patients/1`

**RewritePath:**
```yaml
filters:
  - RewritePath=/api-docs/patients,/v3/api-docs
```

**Example:**
- `/api-docs/patients` → `/v3/api-docs`

#### 2. Custom Filters (Written by us)

**JwtValidation Filter** (our custom filter):
```yaml
filters:
  - JwtValidation  # Custom filter for JWT validation
```

### Creating Custom Filters

**Step 1: Extend AbstractGatewayFilterFactory**

```java
@Component
public class JwtValidationGatewayFilterFactory extends
        AbstractGatewayFilterFactory<Object> {

    @Override
    public GatewayFilter apply(Object config) {
        return (exchange, chain) -> {
            // Filter logic here
            return chain.filter(exchange);
        };
    }
}
```

**Step 2: Implement filter logic**

```java
@Override
public GatewayFilter apply(Object config) {
    return (exchange, chain) -> {
        // 1. Extract token from request
        String token = exchange.getRequest()
            .getHeaders()
            .getFirst(HttpHeaders.AUTHORIZATION);

        // 2. Validate token
        if (token == null || !token.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        // 3. Call auth service to validate
        return webClient.get()
            .uri("/validate")
            .header(HttpHeaders.AUTHORIZATION, token)
            .retrieve()
            .toBodilessEntity()
            .then(chain.filter(exchange));  // Continue if valid
    };
}
```

**Step 3: Register in route configuration**

```yaml
filters:
  - JwtValidation  # Spring auto-discovers by class name
```

### Filter Execution Order

**Order matters!**

```yaml
filters:
  - StripPrefix=1      # 1. Remove /api prefix
  - JwtValidation      # 2. Validate JWT
  - AddRequestHeader=X-Gateway,true  # 3. Add header
```

**Execution:**
1. Strip prefix first
2. Then validate JWT
3. Then add header
4. Forward to backend

**Wrong order:**
```yaml
filters:
  - JwtValidation      # 1. Validate JWT
  - StripPrefix=1      # 2. Remove prefix (too late!)
```

---

## 🔐 JWT Validation Filter

### Purpose

The **JWT Validation Filter** validates JWT tokens before forwarding requests to backend services.

**Why validate at gateway?**
- ✅ Centralized authentication
- ✅ Backend services don't need to validate
- ✅ Reject invalid requests early
- ✅ Consistent security across all services

### Implementation

**File:** `api-gateway/src/main/java/com/pm/apigateway/filter/JwtValidationGatewayFilterFactory.java`

```java
@Component
public class JwtValidationGatewayFilterFactory extends
        AbstractGatewayFilterFactory<Object> {

    private final WebClient webClient;

    public JwtValidationGatewayFilterFactory(@Value("${auth.service.url}") String authServiceUrl) {
        this.webClient = WebClient.builder().baseUrl(authServiceUrl).build();
    }

    @Override
    public GatewayFilter apply(Object config) {
        return (exchange, chain) -> {
            // ⭐ Step 1: Extract Authorization header
            String token = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

            // ⭐ Step 2: Check if token exists and has Bearer prefix
            if (token == null || !token.startsWith("Bearer ")) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            // ⭐ Step 3: Call auth service to validate token
            return webClient.get()
                .uri("/validate")
                .header(HttpHeaders.AUTHORIZATION, token)
                .retrieve()
                .toBodilessEntity()
                .then(chain.filter(exchange));  // Continue if valid
        };
    }
}
```

### How It Works

**Step-by-Step Flow:**

```
1. Client sends request with JWT
   GET /api/patients/1
   Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

2. Gateway receives request
   JwtValidationFilter.apply() called

3. Extract Authorization header
   token = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."

4. Check if token exists
   if (token == null || !token.startsWith("Bearer "))
       → Return 401 Unauthorized

5. Call Auth Service to validate
   GET http://auth-service:4005/validate
   Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

6. Auth Service validates token
   - Parse JWT
   - Verify signature
   - Check expiration
   - Return 200 OK or 401 Unauthorized

7. If valid (200 OK)
   → Continue to backend service
   → Forward request to patient-service

8. If invalid (401 Unauthorized)
   → Return 401 to client
   → Don't forward to backend
```


### Reactive Return Type

**Notice the return type:**
```java
return webClient.get()
    .uri("/validate")
    .header(HttpHeaders.AUTHORIZATION, token)
    .retrieve()
    .toBodilessEntity()
    .then(chain.filter(exchange));  // ⭐ Reactive: Mono<Void>
```

**This is reactive programming!**
- `webClient.get()` returns `Mono<ResponseEntity<Void>>`
- `.then()` chains the next operation
- Non-blocking: thread doesn't wait for auth service response
- Returns immediately, callback executes when response arrives

**Comparison with blocking code:**
```java
// ❌ Blocking (traditional Spring MVC)
ResponseEntity<Void> response = restTemplate.getForEntity(url, Void.class);
if (response.getStatusCode() == HttpStatus.OK) {
    return chain.filter(exchange);
}

// ✅ Non-blocking (Spring WebFlux)
return webClient.get()
    .uri("/validate")
    .retrieve()
    .toBodilessEntity()
    .then(chain.filter(exchange));
```

### Error Handling

**What if auth service is down?**

```java
@RestControllerAdvice
public class JwtValidationException {

    @ExceptionHandler(WebClientResponseException.Unauthorized.class)
    public Mono<Void> handleUnauthorizedException(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }
}
```

**Handles:**
- Auth service returns 401 → Return 401 to client
- Auth service is down → Return 503 Service Unavailable
- Network timeout → Return 504 Gateway Timeout

---

## 🌐 WebClient for HTTP Calls

### What is WebClient?

**WebClient** is Spring's reactive HTTP client for making non-blocking HTTP requests.

**WebClient vs RestTemplate:**

| Aspect | RestTemplate (Old) | WebClient (New) |
|--------|-------------------|-----------------|
| **Model** | Blocking | Non-blocking |
| **Return Type** | Object | Mono/Flux |
| **Performance** | Lower | Higher |
| **Concurrency** | Limited | Excellent |
| **Status** | Maintenance mode | Recommended |

### Creating WebClient

**In JwtValidationGatewayFilterFactory:**

```java
private final WebClient webClient;

public JwtValidationGatewayFilterFactory(@Value("${auth.service.url}") String authServiceUrl) {
    this.webClient = WebClient.builder()
        .baseUrl(authServiceUrl)  // http://auth-service:4005
        .build();
}
```

**Configuration:**
```yaml
# application.yml
auth:
  service:
    url: http://auth-service:4005
```

### Making HTTP Requests

**GET Request:**
```java
webClient.get()
    .uri("/validate")
    .header(HttpHeaders.AUTHORIZATION, token)
    .retrieve()
    .toBodilessEntity()
    .then(chain.filter(exchange));
```

**Breakdown:**
1. `.get()` - HTTP GET method
2. `.uri("/validate")` - Endpoint path
3. `.header()` - Add Authorization header
4. `.retrieve()` - Execute request
5. `.toBodilessEntity()` - Don't parse response body
6. `.then()` - Chain next operation

**POST Request Example:**
```java
webClient.post()
    .uri("/users")
    .bodyValue(user)
    .retrieve()
    .bodyToMono(User.class)
    .subscribe(response -> log.info("Created: {}", response));
```

### Response Handling

**Different response types:**

```java
// No response body
.toBodilessEntity()  // Mono<ResponseEntity<Void>>

// Single object
.bodyToMono(User.class)  // Mono<User>

// List of objects
.bodyToFlux(User.class)  // Flux<User>

// String response
.bodyToMono(String.class)  // Mono<String>
```

### Error Handling

**Handle specific status codes:**

```java
webClient.get()
    .uri("/validate")
    .retrieve()
    .onStatus(
        HttpStatus::is4xxClientError,
        response -> Mono.error(new UnauthorizedException())
    )
    .onStatus(
        HttpStatus::is5xxServerError,
        response -> Mono.error(new ServiceUnavailableException())
    )
    .toBodilessEntity();
```

### Timeout Configuration

**Set timeouts:**

```java
WebClient webClient = WebClient.builder()
    .baseUrl(authServiceUrl)
    .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
    .clientConnector(new ReactorClientHttpConnector(
        HttpClient.create()
            .responseTimeout(Duration.ofSeconds(5))  // 5 second timeout
    ))
    .build();
```

### Why WebClient in Gateway?

**Perfect for API Gateway because:**
- Non-blocking: Can handle many concurrent validations
- Reactive: Fits with Spring Cloud Gateway's reactive model
- Efficient: Doesn't waste threads waiting for responses
- Modern: Recommended by Spring team

**Example:**
```
Traditional (RestTemplate):
Thread 1: Validate token 1 → WAIT → Continue
Thread 2: Validate token 2 → WAIT → Continue
Thread 3: Validate token 3 → WAIT → Continue

Reactive (WebClient):
Thread 1: Start validation 1 → Start validation 2 → Start validation 3 → Handle responses
```

---

## 🔄 Complete Request Flow

### End-to-End Flow: Client to Backend

**Scenario:** Client wants to get patient details

```
Step 1: Client makes request
┌─────────────────────────────────────┐
│ GET /api/patients/1                 │
│ Authorization: Bearer <JWT_TOKEN>   │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 2: API Gateway receives request (Port 4004)
┌─────────────────────────────────────┐
│ API Gateway                         │
│ 1. Match route: /api/patients/**    │
│ 2. Apply filters                    │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 3: StripPrefix filter
┌─────────────────────────────────────┐
│ StripPrefix=1                       │
│ /api/patients/1 → /patients/1       │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 4: JwtValidation filter
┌─────────────────────────────────────┐
│ JwtValidationFilter                 │
│ 1. Extract token from header        │
│ 2. Check Bearer prefix              │
│ 3. Call auth service                │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 5: Validate with Auth Service
┌─────────────────────────────────────┐
│ GET http://auth-service:4005/validate│
│ Authorization: Bearer <JWT_TOKEN>   │
│                                     │
│ Auth Service:                       │
│ - Parse JWT                         │
│ - Verify signature                  │
│ - Check expiration                  │
│ - Return 200 OK or 401 Unauthorized │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 6: If valid, forward to Patient Service
┌─────────────────────────────────────┐
│ GET http://patient-service:4000/patients/1│
│ (No Authorization header needed)    │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 7: Patient Service processes request
┌─────────────────────────────────────┐
│ PatientController.getPatient(1)     │
│ PatientService.getPatient(1)        │
│ patientRepository.findById(1)       │
│ Return PatientResponseDTO           │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 8: Response flows back through gateway
┌─────────────────────────────────────┐
│ Patient Service → API Gateway       │
│ API Gateway → Client                │
│                                     │
│ 200 OK                              │
│ {                                   │
│   "id": 1,                          │
│   "name": "John Doe",               │
│   "email": "john@example.com"       │
│ }                                   │
└─────────────────────────────────────┘
```

### Timing Breakdown

```
Total Time: ~150ms

0ms    - Client sends request to gateway
5ms    - Gateway matches route
10ms   - StripPrefix filter applied
15ms   - JwtValidation filter starts
20ms   - WebClient calls auth service
70ms   - Auth service validates JWT (50ms)
75ms   - Gateway forwards to patient service
125ms  - Patient service queries database (50ms)
130ms  - Patient service returns response
135ms  - Gateway forwards response to client
150ms  - Client receives response ✅
```

### Error Scenarios

#### Scenario 1: Missing JWT Token

```
Client Request:
GET /api/patients/1
(No Authorization header)

Gateway Response:
401 Unauthorized
(Rejected at JwtValidation filter)
```

#### Scenario 2: Invalid JWT Token

```
Client Request:
GET /api/patients/1
Authorization: Bearer invalid_token

Gateway → Auth Service:
GET /validate
Authorization: Bearer invalid_token

Auth Service Response:
401 Unauthorized (Invalid signature)

Gateway Response:
401 Unauthorized
(Rejected after auth service validation)
```

#### Scenario 3: Expired JWT Token

```
Client Request:
GET /api/patients/1
Authorization: Bearer expired_token

Gateway → Auth Service:
GET /validate
Authorization: Bearer expired_token

Auth Service Response:
401 Unauthorized (Token expired)

Gateway Response:
401 Unauthorized
```

#### Scenario 4: Patient Not Found

```
Client Request:
GET /api/patients/999
Authorization: Bearer valid_token

Gateway → Auth Service:
200 OK (Token valid)

Gateway → Patient Service:
GET /patients/999

Patient Service Response:
404 Not Found

Gateway Response:
404 Not Found
(Passes through from patient service)
```

### Success vs Failure Paths

**Success Path:**
```
Client → Gateway → Auth Service (200) → Patient Service (200) → Client (200)
Time: ~150ms
```

**Failure Path (Invalid Token):**
```
Client → Gateway → Auth Service (401) → Client (401)
Time: ~70ms (faster, doesn't reach patient service)
```

---

## 🎓 Key Learning Points

### 1. API Gateway Pattern
- Single entry point for all client requests
- Centralized routing, authentication, and cross-cutting concerns
- Decouples clients from backend services

### 2. Spring Cloud Gateway
- Built on Spring WebFlux (reactive)
- Declarative route configuration (YAML or Java)
- Extensive filter support (built-in and custom)

### 3. Reactive Programming
- Non-blocking I/O with WebFlux
- Mono (0-1 element) and Flux (0-N elements)
- Better resource utilization and scalability

### 4. Route Configuration
- **Predicates** - Match conditions (Path, Method, Header)
- **Filters** - Modify requests/responses (StripPrefix, RewritePath)
- **URI** - Destination service

### 5. Custom Filters
- Extend `AbstractGatewayFilterFactory`
- Implement `apply()` method
- Return `GatewayFilter` with logic

### 6. JWT Validation
- Centralized at gateway level
- Calls auth service to validate tokens
- Rejects invalid requests early

### 7. WebClient
- Reactive HTTP client (replaces RestTemplate)
- Non-blocking, returns Mono/Flux
- Perfect for gateway use cases

### 8. Request Flow
- Client → Gateway → Filters → Backend Service → Gateway → Client
- Filters execute in order
- Errors short-circuit the flow

---

## 🚀 Running the Service

### Prerequisites

1. **Auth Service running** (for JWT validation)
2. **Patient Service running** (backend service)

### Start API Gateway

```bash
cd api-gateway
mvn spring-boot:run
```

**Expected output:**
```
2024-02-12 10:00:00 INFO  ApiGatewayApplication - Starting ApiGatewayApplication
2024-02-12 10:00:01 INFO  NettyWebServer - Netty started on port 4004
2024-02-12 10:00:01 INFO  ApiGatewayApplication - Started on port 4004
```

### Testing

#### Test 1: Login (No JWT required)

```bash
curl -X POST http://localhost:4004/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "password123"
  }'
```

**Expected:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

#### Test 2: Get Patients (JWT required)

```bash
# Without token (should fail)
curl http://localhost:4004/api/patients

# Response: 401 Unauthorized

# With token (should succeed)
curl http://localhost:4004/api/patients \
  -H "Authorization: Bearer <TOKEN_FROM_LOGIN>"

# Response: 200 OK with patient list
```

#### Test 3: Check Route Matching

```bash
# Auth route
curl http://localhost:4004/auth/signup
# → Forwards to http://auth-service:4005/signup

# Patient route
curl http://localhost:4004/api/patients/1 \
  -H "Authorization: Bearer <TOKEN>"
# → Validates JWT → Forwards to http://patient-service:4000/patients/1
```

---

## 📦 Key Dependencies

### pom.xml

```xml
<!-- Spring Cloud Gateway -->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-gateway-server-webflux</artifactId>
</dependency>

<!-- Includes:
     - Spring WebFlux (reactive web)
     - Netty (reactive server)
     - Spring Cloud Gateway (routing)
     - Reactor (reactive streams)
-->
```

### Dependency Management

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2025.1.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

**What it does:** Manages versions of all Spring Cloud dependencies.

---

## 🔗 Integration with Other Services

### Auth Service Integration

**Gateway calls auth service for JWT validation:**

```java
// In JwtValidationGatewayFilterFactory
webClient.get()
    .uri("/validate")  // ⭐ Calls auth-service
    .header(HttpHeaders.AUTHORIZATION, token)
    .retrieve()
    .toBodilessEntity();
```

**Auth Service provides:**
- `/login` - Generate JWT tokens
- `/signup` - Register new users
- `/validate` - Validate JWT tokens

**Communication:** Synchronous HTTP (WebClient)

### Patient Service Integration

**Gateway routes requests to patient service:**

```yaml
- id: patient-service-route
  uri: http://patient-service:4000
  predicates:
    - Path=/api/patients/**
  filters:
    - StripPrefix=1
    - JwtValidation
```

**Patient Service provides:**
- `GET /patients` - List patients
- `GET /patients/{id}` - Get patient by ID
- `POST /patients` - Create patient
- `PUT /patients/{id}` - Update patient
- `DELETE /patients/{id}` - Delete patient

**Communication:** Synchronous HTTP (Gateway forwards requests)

### Architecture Diagram

```
┌─────────────────────────────────────────────────────────┐
│                    Clients                              │
│  (Web, Mobile, Third-party)                             │
└────────────────────────┬────────────────────────────────┘
                         │
                         │ All requests
                         ↓
┌─────────────────────────────────────────────────────────┐
│              API Gateway (4004)                         │
│  • Spring Cloud Gateway                                 │
│  • WebFlux (Reactive)                                   │
│  • JWT Validation                                       │
│  • Route Management                                     │
└────┬──────────┬──────────┬──────────────────────────────┘
     │          │          │
     │          │          └──────────────┐
     ↓          ↓                         ↓
┌─────────┐ ┌─────────┐            ┌─────────┐
│  Auth   │ │ Patient │            │ Billing │
│ Service │ │ Service │            │ Service │
│ (4005)  │ │ (4000)  │            │ (4001)  │
└─────────┘ └────┬────┘            └─────────┘
                 │
                 │ Kafka Events
                 ↓
            ┌─────────┐
            │Analytic │
            │ Service │
            │ (4002)  │
            └─────────┘
```

---

## 📊 Comparison Summary

### All Services Documented So Far

| Service | Port | Key Technology | New Concepts Covered |
|---------|------|----------------|----------------------|
| **Patient Service** | 4000 | REST, JPA, Kafka Producer, gRPC Client | Spring Boot, JPA, DTOs, Kafka Producer, gRPC Client |
| **Auth Service** | 4005 | JWT, Spring Security | JWT tokens, BCrypt, Spring Security, Validation |
| **Billing Service** | 4001, 9001 | gRPC Server | @GrpcService, StreamObserver, ImplBase, Dual ports |
| **Analytic Service** | 4002 | Kafka Consumer | @KafkaListener, Consumer Groups, Offsets |
| **API Gateway** | 4004 | Spring Cloud Gateway, WebFlux | Reactive programming, Routes, Filters, WebClient |

### Technology Comparison

| Technology | Used In | Purpose |
|------------|---------|---------|
| **Spring MVC** | Patient, Auth, Billing | Traditional blocking web |
| **Spring WebFlux** | API Gateway | Reactive non-blocking web |
| **JPA/Hibernate** | Patient, Auth | Database ORM |
| **Kafka Producer** | Patient | Publish events |
| **Kafka Consumer** | Analytic | Consume events |
| **gRPC Client** | Patient | Call billing service |
| **gRPC Server** | Billing | Serve gRPC requests |
| **Spring Cloud Gateway** | API Gateway | Routing and filtering |

---

## 🎉 Congratulations!

You now understand:
- ✅ What an API Gateway is and why it's needed
- ✅ Spring Cloud Gateway architecture
- ✅ Reactive programming with WebFlux
- ✅ Route configuration (predicates, filters, URIs)
- ✅ Custom filter creation
- ✅ JWT validation at gateway level
- ✅ WebClient for non-blocking HTTP calls
- ✅ Complete request flow through gateway

**Next Steps:**
- Explore Infrastructure (AWS CDK, ECS, RDS, MSK)
- Learn about deployment and cloud architecture
- Build your own API Gateway with custom filters!
