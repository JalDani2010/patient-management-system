# Patient Management System - Microservices Architecture

A comprehensive microservices-based patient management system built with Spring Boot, deployed on AWS using Infrastructure as Code.

## 🏗️ Architecture

This project demonstrates a production-ready microservices architecture with:

- **5 Microservices** (Auth, Patient, Billing, Analytics, API Gateway)
- **Event-driven communication** using Apache Kafka
- **gRPC** for inter-service communication
- **JWT-based authentication**
- **AWS deployment** using CDK (Infrastructure as Code)

## 📁 Project Structure

```
patient-management/
├── auth-service/          # JWT authentication & user management
├── patient-service/       # Patient CRUD operations, Kafka producer, gRPC client
├── billing-service/       # Billing operations, gRPC server
├── analytic-service/      # Event processing, Kafka consumer
├── api-gateway/           # API Gateway with Spring Cloud Gateway
└── infrastructure/        # AWS CDK for cloud deployment
```

## 🚀 Services Overview

### 1. Auth Service (Port 4005)
- User registration and login
- JWT token generation and validation
- BCrypt password hashing
- Spring Security integration

**Tech Stack:** Spring Boot, Spring Security, JWT, PostgreSQL

### 2. Patient Service (Port 4000)
- Patient CRUD operations
- Kafka event publishing
- gRPC client for billing service
- RESTful API

**Tech Stack:** Spring Boot, JPA/Hibernate, Kafka Producer, gRPC Client, PostgreSQL

### 3. Billing Service (Ports 4001, 9001)
- Billing operations
- gRPC server implementation
- Dual port architecture (HTTP + gRPC)

**Tech Stack:** Spring Boot, gRPC Server, Protocol Buffers

### 4. Analytic Service (Port 4002)
- Real-time event processing
- Kafka consumer
- Analytics and reporting

**Tech Stack:** Spring Boot, Kafka Consumer, Event-driven architecture

### 5. API Gateway (Port 4004)
- Single entry point for all services
- JWT validation filter
- Reactive routing with Spring Cloud Gateway
- Load balancing

**Tech Stack:** Spring Cloud Gateway, WebFlux, Reactive Programming

### 6. Infrastructure
- AWS CDK for Infrastructure as Code
- VPC, RDS, MSK, ECS, Fargate
- CloudFormation deployment

**Tech Stack:** AWS CDK, Java, CloudFormation

## 🛠️ Technologies Used

| Category | Technology |
|----------|------------|
| **Language** | Java 21 |
| **Framework** | Spring Boot 3.4.1 |
| **Database** | PostgreSQL |
| **Messaging** | Apache Kafka |
| **RPC** | gRPC, Protocol Buffers |
| **API Gateway** | Spring Cloud Gateway |
| **Security** | Spring Security, JWT |
| **Cloud** | AWS (ECS, Fargate, RDS, MSK) |
| **IaC** | AWS CDK |
| **Build Tool** | Maven |
| **Containerization** | Docker |

## 📚 Documentation

Each service has comprehensive beginner-friendly documentation:

- [Patient Service Documentation](patient-service/patient-service_understand.md) - 1,178 lines
- [Auth Service Documentation](auth-service/auth-service_understand.md) - 1,047 lines
- [Billing Service Documentation](billing-service/billing-service_understand.md) - 1,046 lines
- [Analytic Service Documentation](analytic-service/analytic-service_understand.md) - 1,136 lines
- [API Gateway Documentation](api-gateway/api-gateway_understand.md) - 1,173 lines
- [Infrastructure Documentation](infrastructure/infrastructure_understand.md) - 1,628 lines

**Total: 7,208 lines of detailed technical documentation!**

## 🔧 Prerequisites

- Java 21
- Maven 3.8+
- Docker & Docker Compose
- PostgreSQL
- Apache Kafka
- AWS Account (for cloud deployment)
- LocalStack (for local AWS testing)

## 🚀 Getting Started

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/patient-management-system.git
cd patient-management-system
```

### 2. Build All Services

```bash
# Build all services
mvn clean install
```

### 3. Run Services Locally

```bash
# Start each service in separate terminals

# Terminal 1: Auth Service
cd auth-service
mvn spring-boot:run

# Terminal 2: Patient Service
cd patient-service
mvn spring-boot:run

# Terminal 3: Billing Service
cd billing-service
mvn spring-boot:run

# Terminal 4: Analytic Service
cd analytic-service
mvn spring-boot:run

# Terminal 5: API Gateway
cd api-gateway
mvn spring-boot:run
```

### 4. Deploy to AWS

```bash
# Build CDK infrastructure
cd infrastructure
mvn exec:java

# Deploy to AWS (or LocalStack)
./localstack-deploy.sh
```

## 📡 API Endpoints

### Auth Service
- `POST /signup` - Register new user
- `POST /login` - Login and get JWT token
- `GET /validate` - Validate JWT token

### Patient Service (via API Gateway)
- `GET /api/patients` - List all patients
- `GET /api/patients/{id}` - Get patient by ID
- `POST /api/patients` - Create new patient
- `PUT /api/patients/{id}` - Update patient
- `DELETE /api/patients/{id}` - Delete patient

## 🏛️ Architecture Patterns

- **Microservices Architecture**
- **Event-Driven Architecture** (Kafka)
- **API Gateway Pattern**
- **Service Discovery** (AWS Cloud Map)
- **Infrastructure as Code** (AWS CDK)
- **Reactive Programming** (WebFlux)
- **Repository Pattern**
- **DTO Pattern**

## 🔐 Security

- JWT-based authentication
- BCrypt password hashing
- API Gateway JWT validation
- VPC network isolation
- Security groups and IAM roles

## 📊 Monitoring & Logging

- CloudWatch Logs for all services
- Health checks for databases and services
- Application Load Balancer health monitoring

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

## 📄 License

This project is licensed under the MIT License.

## 👨‍💻 Author

**Your Name**

## 🙏 Acknowledgments

- Spring Boot team for excellent framework
- AWS for cloud infrastructure
- Apache Kafka for event streaming
- gRPC for efficient RPC communication

