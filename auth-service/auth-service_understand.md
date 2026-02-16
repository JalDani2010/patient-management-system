# Auth Service - Complete Technical Understanding Guide

## 📚 Table of Contents
1. [Overview](#overview)
2. [Folder Structure](#folder-structure)
3. [Authentication vs Authorization](#authentication-vs-authorization)
4. [JWT (JSON Web Tokens)](#jwt-json-web-tokens)
5. [Password Hashing with BCrypt](#password-hashing-with-bcrypt)
6. [Spring Security Framework](#spring-security-framework)
7. [Validation Annotations](#validation-annotations)
8. [Optional Pattern in Java](#optional-pattern-in-java)
9. [Security Best Practices](#security-best-practices)
10. [Complete Authentication Flow](#complete-authentication-flow)

---

## 🎯 Overview

**Auth Service** is a microservice responsible for user authentication and authorization. It:
- Handles user registration (signup)
- Authenticates users (login)
- Generates JWT tokens for authenticated users
- Validates JWT tokens for other services
- Stores user credentials securely with BCrypt hashing
- Runs on port **4005**

**Key Difference from Patient Service:**
- Patient Service manages business data (patients)
- Auth Service manages security and access control

---

## 📁 Folder Structure

```
auth-service/
├── src/
│   ├── main/
│   │   ├── java/com/pm/authservice/
│   │   │   ├── AuthServiceApplication.java    # Main entry point
│   │   │   ├── config/
│   │   │   │   └── SecurityConfig.java        # Spring Security configuration
│   │   │   ├── controller/
│   │   │   │   └── AuthController.java        # Login/Signup/Validate endpoints
│   │   │   ├── dto/
│   │   │   │   ├── LoginRequestDTO.java       # Login input
│   │   │   │   ├── LoginResponseDTO.java      # JWT token response
│   │   │   │   ├── SignupRequestDTO.java      # Signup input
│   │   │   │   └── SignupResponseDTO.java     # Signup confirmation
│   │   │   ├── model/
│   │   │   │   └── User.java                  # User entity (id, email, password, role)
│   │   │   ├── repository/
│   │   │   │   └── UserRepository.java        # Database access
│   │   │   ├── service/
│   │   │   │   ├── AuthService.java           # Authentication logic
│   │   │   │   └── UserService.java           # User CRUD operations
│   │   │   └── util/
│   │   │       └── Jwtutil.java               # JWT generation & validation
│   │   └── resources/
│   │       ├── application.properties          # JWT secret, port config
│   │       └── data.sql                        # Test user data
│   └── test/
├── Dockerfile                                   # Container definition
└── pom.xml                                      # Maven dependencies
```

---

## 🔐 Authentication vs Authorization

### Authentication
**"Who are you?"** - Verifying identity

**Example:**
- User provides email and password
- System checks if credentials match
- If valid, user is authenticated

### Authorization
**"What can you do?"** - Verifying permissions

**Example:**
- User has role "ADMIN"
- System checks if ADMIN can delete patients
- If allowed, action is authorized

### In This Service

```
┌─────────────────────────────────────────────────────────┐
│                    Auth Service                         │
├─────────────────────────────────────────────────────────┤
│  Authentication:                                        │
│  ✓ Login (verify email + password)                     │
│  ✓ Generate JWT token                                  │
│  ✓ Validate JWT token                                  │
├─────────────────────────────────────────────────────────┤
│  Authorization:                                         │
│  ✓ Store user roles (ADMIN, USER)                      │
│  ✓ Include role in JWT token                           │
│  ✗ Role enforcement (done by API Gateway)              │
└─────────────────────────────────────────────────────────┘
```

---

## 🎫 JWT (JSON Web Tokens)

### What is JWT?
JWT is a **compact, self-contained token** for securely transmitting information between parties.

**Think of it like:** A digital passport that proves your identity without needing to check the database every time.

### JWT Structure

A JWT has 3 parts separated by dots (`.`):

```
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyQGV4YW1wbGUuY29tIn0.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c
│                     │                                │
│     HEADER          │         PAYLOAD                │         SIGNATURE
```

#### 1. **Header** (Algorithm & Token Type)
```json
{
  "alg": "HS256",
  "typ": "JWT"
}
```
- `alg`: Signing algorithm (HMAC SHA256)
- `typ`: Token type (JWT)

#### 2. **Payload** (Claims/Data)
```json
{
  "sub": "user@example.com",
  "role": "ADMIN",
  "iat": 1707648000,
  "exp": 1707651600
}
```
- `sub`: Subject (user identifier)
- `role`: Custom claim (user role)
- `iat`: Issued at (timestamp)
- `exp`: Expiration time (timestamp)

#### 3. **Signature** (Verification)
```
HMACSHA256(
  base64UrlEncode(header) + "." + base64UrlEncode(payload),
  secret_key
)
```
- Ensures token hasn't been tampered with
- Only server with secret key can verify

### JWT in Auth Service

#### **Token Validation**
```java
public void validateToken(String token) {
    try {
        Jwts.parser()
            .verifyWith((SecretKey) secretKey)
            .build()
            .parseSignedClaims(token);
    } catch (SignatureException e) {
        throw new JwtException("Invalid JWT signature");
    } catch (JwtException e) {
        throw new JwtException("Invalid JWT");
    }
}
```

**What happens:**
1. Parse the token
2. Verify signature with secret key
3. Check expiration automatically
4. Throw exception if invalid

### JWT Benefits

| Benefit | Description |
|---------|-------------|
| **Stateless** | No need to store sessions on server |
| **Scalable** | Works across multiple servers |
| **Self-contained** | Contains all user info |
| **Compact** | Small size, easy to transmit |
| **Secure** | Cryptographically signed |

### JWT Security Considerations

**✅ DO:**
- Use strong secret key (32+ characters)
- Set short expiration time (1 hour)
- Use HTTPS only
- Validate signature on every request

**❌ DON'T:**
- Store sensitive data in payload (it's base64, not encrypted!)
- Share secret key
- Use same secret across environments
- Store JWT in localStorage (XSS vulnerable)

---

## 🔒 Password Hashing with BCrypt

### Why Hash Passwords?

**Problem:** Storing plain text passwords is dangerous!

```
❌ BAD: Database stores "password123"
✅ GOOD: Database stores "$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi"
```

**If database is compromised:**
- Plain text: Attacker knows all passwords
- Hashed: Attacker gets useless strings

### What is BCrypt?

BCrypt is a **password hashing function** designed to be slow and resistant to brute-force attacks.

**Key Features:**
1. **One-way function**: Cannot reverse hash to get password
2. **Salt**: Random data added to password before hashing
3. **Cost factor**: Adjustable computational cost (default: 10)
4. **Slow by design**: Makes brute-force attacks impractical

### BCrypt Hash Structure

```
$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy
│  │  │ │                                                  │
│  │  │ └─────────────────── Hash (31 chars) ─────────────┘
│  │  └─ Salt (22 chars)
│  └─ Cost factor (2^10 = 1024 rounds)
└─ Algorithm version (2a)
```

### BCrypt in Auth Service

#### **SecurityConfig.java - Bean Definition**
```java
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

**What this does:**
- Creates a `PasswordEncoder` bean
- Spring injects it wherever needed
- Uses default cost factor (10)

#### **AuthService.java - Hashing Password on Signup**
```java
public Optional<SignupResponseDTO> signup(SignupRequestDTO signupRequestDTO) {

    // Check if user already exists
    Optional<User> existingUser = userService.findByEmail(signupRequestDTO.getEmail());
    if (existingUser.isPresent()) {
        return Optional.empty();
    }

    User newUser = new User();
    newUser.setEmail(signupRequestDTO.getEmail());

    // Hash the password before storing
    String hashedPassword = passwordEncoder.encode(signupRequestDTO.getPassword());
    newUser.setPassword(hashedPassword);

    // Set role (default to USER if not provided)
    String role = signupRequestDTO.getRole();
    if (role == null || role.trim().isEmpty()) {
        role = "USER";
    }
    newUser.setRole(role);

    User savedUser = userService.save(newUser);
    return Optional.of(new SignupResponseDTO("User registered successfully", savedUser.getEmail()));
}
```

**Flow:**
1. User submits: `password123`
2. BCrypt hashes: `$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi`
3. Hashed password stored in database
4. Original password never stored

#### **AuthService.java - Verifying Password on Login**
```java
public Optional<String> authenticate(LoginRequestDTO loginRequestDTO) {

    // Find user by email
    Optional<User> userOptional = userService.findByEmail(loginRequestDTO.getEmail());
    if (userOptional.isEmpty()) {
        return Optional.empty();
    }

    User user = userOptional.get();

    // Compare provided password with stored hash
    boolean passwordMatches = passwordEncoder.matches(
        loginRequestDTO.getPassword(),  // Plain text from user
        user.getPassword()               // Hashed from database
    );

    if (!passwordMatches) {
        return Optional.empty();
    }

    // Generate JWT token
    String token = jwtUtil.generateToken(user.getEmail(), user.getRole());
    return Optional.of(token);
}
```

**Flow:**
1. User submits: `password123`
2. Fetch stored hash from database
3. BCrypt hashes submitted password with same salt
4. Compare hashes
5. If match, generate JWT token

### BCrypt vs Other Hashing

| Algorithm | Speed | Security | Use Case |
|-----------|-------|----------|----------|
| **MD5** | Very Fast | ❌ Broken | Never use for passwords |
| **SHA-256** | Fast | ⚠️ Too fast | File integrity, not passwords |
| **BCrypt** | Slow | ✅ Secure | Password hashing |
| **Argon2** | Slow | ✅ Very Secure | Modern alternative |

**Why slow is good for passwords:**
- Attacker tries 1 billion passwords/second with SHA-256
- Attacker tries 1,000 passwords/second with BCrypt
- Makes brute-force attacks impractical

---

## 🛡️ Spring Security Framework

### What is Spring Security?

Spring Security is a powerful framework for **authentication and authorization** in Spring applications.

**Default Behavior (if not configured):**
- Generates random password on startup
- Requires authentication for all endpoints
- Provides login page

**Our Configuration:**
- Disable default security
- Allow all requests (authentication done by API Gateway)
- Only provide password encoding

### SecurityConfig.java Explained

```java
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

#### **Breaking Down the Configuration:**

**1. SecurityFilterChain Bean:**
```java
http.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
```
- `authorizeHttpRequests()`: Configure request authorization
- `anyRequest().permitAll()`: Allow all requests without authentication
- **Why?** API Gateway handles authentication, not this service

**2. Disable CSRF:**
```java
.csrf(AbstractHttpConfigurer::disable)
```
- CSRF (Cross-Site Request Forgery) protection disabled
- **Why?** Not needed for stateless JWT authentication
- **When needed?** Session-based authentication with cookies

**3. PasswordEncoder Bean:**
```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```
- Creates BCrypt encoder
- Spring injects it into `AuthService`
- Used for hashing and verifying passwords

### Spring Security Dependencies

**pom.xml:**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

**What it provides:**
- `PasswordEncoder` interface
- `BCryptPasswordEncoder` implementation
- Security configuration classes
- Authentication/Authorization framework

---

## ✅ Validation Annotations

### What is Bean Validation?

Bean Validation (JSR-380) is a Java specification for validating object properties using annotations.

**Benefits:**
- Declarative validation (annotations on fields)
- Automatic validation by Spring
- Consistent error messages
- Reduces boilerplate code

### Validation in DTOs

#### **LoginRequestDTO.java**
```java
public class LoginRequestDTO {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters long")
    private String password;
}
```

#### **SignupRequestDTO.java**
```java
public class SignupRequestDTO {

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters long")
    private String password;

    private String role;  // Optional, no validation
}
```

### Common Validation Annotations

| Annotation | Purpose | Example |
|------------|---------|---------|
| `@NotNull` | Field cannot be null | `@NotNull String name` |
| `@NotBlank` | String cannot be null, empty, or whitespace | `@NotBlank String email` |
| `@NotEmpty` | Collection/String cannot be null or empty | `@NotEmpty List<String> items` |
| `@Email` | Must be valid email format | `@Email String email` |
| `@Size(min, max)` | String/Collection size constraints | `@Size(min=8) String password` |
| `@Min(value)` | Number must be >= value | `@Min(18) int age` |
| `@Max(value)` | Number must be <= value | `@Max(100) int percentage` |
| `@Pattern(regex)` | Must match regex pattern | `@Pattern(regexp="[0-9]+")` |
| `@Past` | Date must be in the past | `@Past LocalDate birthDate` |
| `@Future` | Date must be in the future | `@Future LocalDate appointmentDate` |

### Triggering Validation

#### **Controller with @Valid**
```java
@PostMapping("/signup")
public ResponseEntity<SignupResponseDTO> signup(@Valid @RequestBody SignupRequestDTO signupRequestDTO) {
    // If validation fails, Spring automatically returns 400 Bad Request
    // If validation passes, method executes
    Optional<SignupResponseDTO> responseOptional = authService.signup(signupRequestDTO);

    if(responseOptional.isEmpty()) {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    return ResponseEntity.status(HttpStatus.CREATED).body(responseOptional.get());
}
```

**`@Valid` annotation:**
- Triggers validation on `SignupRequestDTO`
- Checks all validation annotations
- If validation fails, returns 400 with error details
- If validation passes, continues execution

---

## 🎁 Optional Pattern in Java

### What is Optional?

`Optional<T>` is a container object that may or may not contain a non-null value.

**Purpose:** Avoid `NullPointerException` and make null-handling explicit.

### Without Optional (Old Way)

```java
public String authenticate(LoginRequestDTO dto) {
    User user = userService.findByEmail(dto.getEmail());

    if (user == null) {  // Null check required
        return null;
    }

    if (!passwordMatches(dto.getPassword(), user.getPassword())) {
        return null;
    }

    return generateToken(user);
}

// Caller must remember to check for null
String token = authenticate(dto);
if (token != null) {  // Easy to forget!
    // Use token
}
```

### With Optional (Modern Way)

```java
public Optional<String> authenticate(LoginRequestDTO dto) {
    Optional<User> userOptional = userService.findByEmail(dto.getEmail());

    if (userOptional.isEmpty()) {
        return Optional.empty();  // Explicit: no value
    }

    User user = userOptional.get();

    if (!passwordMatches(dto.getPassword(), user.getPassword())) {
        return Optional.empty();
    }

    String token = generateToken(user);
    return Optional.of(token);  // Explicit: has value
}

// Caller knows it might be empty
Optional<String> tokenOptional = authenticate(dto);
if (tokenOptional.isEmpty()) {
    // Handle failure
} else {
    String token = tokenOptional.get();
    // Use token
}
```

### Optional Methods

#### **Creating Optional**
```java
Optional<String> empty = Optional.empty();              // Empty optional
Optional<String> present = Optional.of("value");        // Non-null value
Optional<String> nullable = Optional.ofNullable(null);  // Might be null
```

#### **Checking Presence**
```java
optional.isPresent()   // true if value exists
optional.isEmpty()     // true if no value (Java 11+)
```

#### **Getting Value**
```java
optional.get()                          // Get value (throws if empty!)
optional.orElse("default")              // Get value or default
optional.orElseGet(() -> "computed")    // Get value or compute default
optional.orElseThrow()                  // Get value or throw exception
```

### Optional in Auth Service

#### **AuthService.java - authenticate()**
```java
public Optional<String> authenticate(LoginRequestDTO loginRequestDTO) {
    Optional<User> userOptional = userService.findByEmail(loginRequestDTO.getEmail());

    if (userOptional.isEmpty()) {
        return Optional.empty();  // User not found
    }

    User user = userOptional.get();
    boolean passwordMatches = passwordEncoder.matches(
        loginRequestDTO.getPassword(),
        user.getPassword()
    );

    if (!passwordMatches) {
        return Optional.empty();  // Wrong password
    }

    String token = jwtUtil.generateToken(user.getEmail(), user.getRole());
    return Optional.of(token);  // Success
}
```

#### **AuthController.java - Handling Optional**
```java
@RequestMapping("/login")
public ResponseEntity<LoginResponseDTO> login(@RequestBody LoginRequestDTO loginRequestDTO) {
    Optional<String> tokenOptional = authService.authenticate(loginRequestDTO);

    if(tokenOptional.isEmpty()) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    String token = tokenOptional.get();
    return ResponseEntity.ok(new LoginResponseDTO(token));
}
```

---

## 🔐 Security Best Practices

### 1. **Never Store Plain Text Passwords**
```java
❌ BAD:
user.setPassword(signupDTO.getPassword());

✅ GOOD:
String hashedPassword = passwordEncoder.encode(signupDTO.getPassword());
user.setPassword(hashedPassword);
```

### 2. **Use Strong Secret Keys**
```properties
# application.properties
❌ BAD: jwt.secret=mysecret
✅ GOOD: jwt.secret=Hi/Na3x1tOiQFoLS/I67qM4Cod+30ztpScL6dW+bPv4=w
```
- Minimum 32 characters
- Use random generator
- Different per environment

### 3. **Set Token Expiration**
```java
.expiration(new Date(System.currentTimeMillis() + 3600000))  // 1 hour
```
- Short expiration reduces risk
- Use refresh tokens for longer sessions

### 4. **Validate All Inputs**
```java
@NotBlank(message = "Email is required")
@Email(message = "Invalid email format")
private String email;
```
- Prevent injection attacks
- Ensure data integrity

### 5. **Use HTTPS in Production**
- Encrypts data in transit
- Prevents token interception
- Essential for JWT security

### 6. **Don't Expose Sensitive Data**
```java
❌ BAD: Return password in response
✅ GOOD: Return only email and success message
```

### 7. **Handle Errors Securely**
```java
// Don't reveal if email exists
if (userOptional.isEmpty() || !passwordMatches) {
    return Optional.empty();  // Generic error
}
```
- Don't reveal user existence
- Use generic error messages
- Log details server-side only

---

## 🔄 Complete Authentication Flow

### 1. User Signup Flow

```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │ POST /signup
       │ { email, password, role }
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Auth Controller                       │
│  @PostMapping("/signup")                                 │
│  @Valid validates input                                  │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Auth Service                          │
│  1. Check if email exists                                │
│  2. Hash password with BCrypt                            │
│  3. Set default role if not provided                     │
│  4. Save user to database                                │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                  User Repository                         │
│  save(user) → PostgreSQL                                 │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Response                              │
│  201 Created                                             │
│  { message: "User registered successfully",              │
│    email: "user@example.com" }                           │
└──────────────────────────────────────────────────────────┘
```

### 2. User Login Flow

```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │ POST /login
       │ { email, password }
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Auth Controller                       │
│  @RequestMapping("/login")                               │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Auth Service                          │
│  1. Find user by email                                   │
│  2. Compare password with BCrypt                         │
│  3. Generate JWT token                                   │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                    JWT Util                              │
│  generateToken(email, role)                              │
│  - Create payload with email, role                       │
│  - Set expiration (1 hour)                               │
│  - Sign with secret key                                  │
│  - Return JWT string                                     │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Response                              │
│  200 OK                                                  │
│  { token: "eyJhbGciOiJIUzI1NiJ9..." }                    │
└──────────────────────────────────────────────────────────┘
```

### 3. Token Validation Flow

```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │ GET /validate
       │ Authorization: Bearer <token>
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Auth Controller                       │
│  1. Extract token from Authorization header              │
│  2. Remove "Bearer " prefix                              │
│  3. Call authService.validateToken()                     │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                    JWT Util                              │
│  validateToken(token)                                    │
│  - Parse token                                           │
│  - Verify signature with secret key                      │
│  - Check expiration                                      │
│  - Throw exception if invalid                            │
└──────┬───────────────────────────────────────────────────┘
       │
       ↓
┌──────────────────────────────────────────────────────────┐
│                    Response                              │
│  ✓ Valid: 200 OK                                         │
│  ✗ Invalid: 401 Unauthorized                             │
└──────────────────────────────────────────────────────────┘
```

### 4. Complete System Flow

```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       │ 1. POST /auth/signup
       ↓
┌──────────────────┐
│   Auth Service   │  → User created, password hashed
└──────┬───────────┘
       │
       │ 2. POST /auth/login
       ↓
┌──────────────────┐
│   Auth Service   │  → JWT token generated
└──────┬───────────┘
       │
       │ 3. GET /api/patients
       │    Authorization: Bearer <token>
       ↓
┌──────────────────┐
│   API Gateway    │  → Validates token with Auth Service
└──────┬───────────┘
       │
       │ 4. Token valid, forward request
       ↓
┌──────────────────┐
│ Patient Service  │  → Returns patient data
└──────────────────┘
```

---

## 📖 API Endpoints

### 1. **Signup**
```http
POST /signup
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password123",
  "role": "USER"
}
```

**Success Response (201 Created):**
```json
{
  "message": "User registered successfully",
  "email": "user@example.com"
}
```

**Error Response (409 Conflict):**
```
User already exists
```

### 2. **Login**
```http
POST /login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password123"
}
```

**Success Response (200 OK):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyQGV4YW1wbGUuY29tIiwicm9sZSI6IlVTRVIiLCJpYXQiOjE3MDc2NDgwMDAsImV4cCI6MTcwNzY1MTYwMH0.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c"
}
```

**Error Response (401 Unauthorized):**
```
Invalid credentials
```

### 3. **Validate Token**
```http
GET /validate
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**Success Response (200 OK):**
```
Token is valid
```

**Error Response (401 Unauthorized):**
```
Invalid or expired token
```

---

## 🎓 Key Learning Points

### 1. **JWT vs Session-Based Authentication**

| Aspect | JWT | Session |
|--------|-----|---------|
| **Storage** | Client-side (token) | Server-side (session store) |
| **Scalability** | Excellent (stateless) | Limited (requires shared storage) |
| **Security** | Token can't be revoked easily | Can revoke session anytime |
| **Size** | Larger (sent with every request) | Smaller (just session ID) |
| **Best For** | Microservices, APIs | Monolithic apps |

### 2. **Password Security Layers**
1. **Hashing**: One-way transformation (BCrypt)
2. **Salting**: Random data added (automatic in BCrypt)
3. **Cost Factor**: Computational difficulty (2^10 rounds)
4. **Validation**: Input validation (@NotBlank, @Size)

### 3. **Separation of Concerns**
- **AuthController**: HTTP handling
- **AuthService**: Business logic
- **UserService**: Data access
- **Jwtutil**: Token operations
- **SecurityConfig**: Security setup

### 4. **Error Handling Strategy**
- Generic errors for security (don't reveal user existence)
- Specific errors for validation (help user fix input)
- HTTP status codes (401, 409, 400, 201)

---

## 🚀 Running the Service

### Prerequisites
- Java 21
- Maven 3.9+
- PostgreSQL

### Local Development

```bash
# 1. Start PostgreSQL
docker run -d -p 5432:5432 \
  -e POSTGRES_DB=authdb \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=password \
  postgres:15

# 2. Run the service
./mvnw spring-boot:run

# 3. Test signup
curl -X POST http://localhost:4005/signup \
  -H "Content-Type: application/json" \
  -d '{"email":"test@test.com","password":"password123","role":"USER"}'

# 4. Test login
curl -X POST http://localhost:4005/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@test.com","password":"password123"}'

# 5. Test validation
curl -X GET http://localhost:4005/validate \
  -H "Authorization: Bearer <token>"
```

---

## 📚 Key Dependencies

### JWT Library (jjwt)
```xml
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
```
- JWT creation and parsing
- Signature verification
- Claims management

### Spring Security
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```
- BCrypt password encoder
- Security configuration
- Authentication framework

### Validation
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```
- Bean validation annotations
- Automatic validation
- Error handling

---

## 🔗 Integration with Other Services

### API Gateway
- Calls `/validate` endpoint to verify tokens
- Forwards requests if token is valid
- Returns 401 if token is invalid

### Patient Service
- Doesn't directly interact with Auth Service
- Receives authenticated requests from API Gateway
- Trusts API Gateway's validation

---

**End of Auth Service Understanding Document**

    private final Key secretKey;

    public Jwtutil(@Value("${jwt.secret}") String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(String email, String role) {
        return Jwts.builder()
                .subject(email)                                    // User email
                .claim("role", role)                               // User role
                .issuedAt(new Date())                              // Current time
                .expiration(new Date(System.currentTimeMillis() + 3600000))  // 1 hour
                .signWith(secretKey)                               // Sign with secret
                .compact();                                        // Build token
    }
}
```

**Step-by-step:**
1. Load secret key from `application.properties`
2. Convert secret to HMAC key
3. Build JWT with:
   - Subject: user email
   - Custom claim: user role
   - Issued at: current timestamp
   - Expiration: 1 hour from now
4. Sign with secret key
5. Return compact string


