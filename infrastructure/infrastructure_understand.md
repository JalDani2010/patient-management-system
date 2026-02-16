# Infrastructure - Technical Documentation for Beginners

## 📋 Table of Contents
1. [Overview](#-overview)
2. [What is Infrastructure as Code (IaC)?](#-what-is-infrastructure-as-code-iac)
3. [AWS CDK (Cloud Development Kit)](#-aws-cdk-cloud-development-kit)
4. [VPC (Virtual Private Cloud)](#-vpc-virtual-private-cloud)
5. [RDS (Relational Database Service)](#-rds-relational-database-service)
6. [MSK (Managed Streaming for Apache Kafka)](#-msk-managed-streaming-for-apache-kafka)
7. [ECS (Elastic Container Service)](#-ecs-elastic-container-service)
8. [Fargate (Serverless Containers)](#-fargate-serverless-containers)
9. [Application Load Balancer](#-application-load-balancer)
10. [CloudFormation](#-cloudformation)
11. [Complete Deployment Flow](#-complete-deployment-flow)
12. [Key Learning Points](#-key-learning-points)

---

## 🏗️ Overview

### What is This Folder?

The **infrastructure** folder contains code that defines and deploys the entire cloud infrastructure for our Patient Management System on AWS.

**What's different from previous services?**
- Previous services: Application code (Java, Spring Boot)
- This folder: Infrastructure code (AWS resources, networking, databases)

**Key file:**
- `LocalStack.java` - Defines all AWS resources using AWS CDK

### What Gets Deployed?

```
┌─────────────────────────────────────────────────────────────┐
│                    AWS Cloud                                │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │              VPC (Virtual Network)                  │   │
│  │                                                     │   │
│  │  ┌──────────────┐  ┌──────────────┐               │   │
│  │  │ Public Subnet│  │Private Subnet│               │   │
│  │  │              │  │              │               │   │
│  │  │  ┌────────┐  │  │  ┌────────┐ │               │   │
│  │  │  │  ALB   │  │  │  │  ECS   │ │               │   │
│  │  │  │(Gateway)│  │  │  │Services│ │               │   │
│  │  │  └────────┘  │  │  └────────┘ │               │   │
│  │  │              │  │              │               │   │
│  │  │              │  │  ┌────────┐ │               │   │
│  │  │              │  │  │  RDS   │ │               │   │
│  │  │              │  │  │(Postgres)│               │   │
│  │  │              │  │  └────────┘ │               │   │
│  │  │              │  │              │               │   │
│  │  │              │  │  ┌────────┐ │               │   │
│  │  │              │  │  │  MSK   │ │               │   │
│  │  │              │  │  │(Kafka) │ │               │   │
│  │  │              │  │  └────────┘ │               │   │
│  │  └──────────────┘  └──────────────┘               │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

**Resources created:**
1. **VPC** - Isolated network for our services
2. **RDS** - Managed PostgreSQL databases (2 instances)
3. **MSK** - Managed Kafka cluster
4. **ECS Cluster** - Container orchestration
5. **Fargate Services** - Serverless containers for each microservice
6. **Application Load Balancer** - Routes traffic to API Gateway
7. **CloudWatch Logs** - Centralized logging

---

## 🏗️ What is Infrastructure as Code (IaC)?

### Traditional Infrastructure Setup

**Before IaC (Manual setup):**
```
1. Log into AWS Console
2. Click "Create VPC"
3. Fill out form manually
4. Click "Create Database"
5. Fill out form manually
6. Click "Create Container Service"
7. Fill out form manually
... (repeat for every resource)

Problems:
❌ Time-consuming (hours/days)
❌ Error-prone (typos, missed settings)
❌ Not reproducible (hard to recreate)
❌ No version control
❌ Hard to share with team
```

### Infrastructure as Code (IaC)

**With IaC (Code-based setup):**
```java
// Define infrastructure in code
Vpc vpc = Vpc.Builder.create(this, "MyVpc").build();
DatabaseInstance db = DatabaseInstance.Builder.create(this, "MyDB").build();
FargateService service = FargateService.Builder.create(this, "MyService").build();

// Deploy with one command
mvn exec:java
```

**Benefits:**
- ✅ Fast (minutes instead of hours)
- ✅ Reproducible (same result every time)
- ✅ Version controlled (Git)
- ✅ Shareable (team can use same code)
- ✅ Testable (can test infrastructure changes)
- ✅ Documented (code is documentation)

### IaC Tools Comparison

| Tool | Language | Cloud | Approach |
|------|----------|-------|----------|
| **AWS CDK** | Java, TypeScript, Python | AWS | Imperative (code) |
| **Terraform** | HCL | Multi-cloud | Declarative (config) |
| **CloudFormation** | JSON/YAML | AWS | Declarative (config) |
| **Pulumi** | Any language | Multi-cloud | Imperative (code) |

**We use AWS CDK because:**
- Write infrastructure in Java (same language as our services)
- Type-safe (compiler catches errors)
- Reusable components (methods, classes)
- Generates CloudFormation templates automatically

---

## ☁️ AWS CDK (Cloud Development Kit)

### What is AWS CDK?

**AWS CDK** is a framework for defining cloud infrastructure using programming languages like Java, TypeScript, or Python.

**How it works:**
```
Java Code (CDK)
    ↓
CDK Synthesizes
    ↓
CloudFormation Template (JSON)
    ↓
AWS CloudFormation Deploys
    ↓


### Our CDK Application

**File:** `infrastructure/src/main/java/com/pm/stack/LocalStack.java`

```java
public static void main(String[] args) {
    // 1. Create CDK App
    App app = new App(AppProps.builder().outdir("./cdk.out").build());

    // 2. Create Stack
    StackProps props = StackProps.builder()
        .synthesizer(new BootstraplessSynthesizer())
        .build();

    new LocalStack(app, "LocalStack", props);

    // 3. Synthesize CloudFormation template
    app.synth();
    System.out.println("Stack created");
}
```

**What happens:**
1. Creates CDK App
2. Creates Stack with resources
3. Synthesizes to CloudFormation template (`cdk.out/LocalStack.template.json`)
4. Template can be deployed to AWS

### CDK Builder Pattern

**All CDK constructs use the Builder pattern:**

```java
Vpc vpc = Vpc.Builder
    .create(this, "MyVpc")           // Required: scope and ID
    .vpcName("PatientManagementVpc") // Optional: VPC name
    .maxAzs(2)                       // Optional: availability zones
    .build();                        // Build the construct
```

**Pattern:**
1. `Builder.create(scope, id)` - Start building
2. `.property(value)` - Set properties
3. `.build()` - Create the construct

---

## 🌐 VPC (Virtual Private Cloud)

### What is a VPC?

**VPC (Virtual Private Cloud)** is an isolated network in AWS where you deploy your resources.

**Think of it like:**
- Your own private data center in the cloud
- Isolated from other AWS customers
- You control IP addresses, subnets, routing

### Why Do We Need a VPC?

**Without VPC:**
```
Internet
    ↓
Your Database (Public IP) ← ❌ Anyone can try to connect!
```

**With VPC:**
```
Internet
    ↓
VPC (Private Network)
    ├── Public Subnet (Load Balancer) ← ✅ Only this is accessible
    └── Private Subnet
         ├── Database ← ✅ Protected, not accessible from internet
         └── Services ← ✅ Protected, not accessible from internet
```

### VPC Components

#### 1. CIDR Block

**CIDR (Classless Inter-Domain Routing)** defines the IP address range for your VPC.

```java
Vpc vpc = Vpc.Builder.create(this, "MyVpc")
    .cidrBlock("10.0.0.0/16")  // IP range: 10.0.0.0 to 10.0.255.255
    .build();
```

**What it means:**
- `10.0.0.0/16` = 65,536 IP addresses
- All resources in VPC get IPs from this range

#### 2. Subnets

**Subnet** is a subdivision of the VPC.

**Types:**
- **Public Subnet** - Has internet access (for load balancers)
- **Private Subnet** - No direct internet access (for databases, services)

```
VPC (10.0.0.0/16)
├── Public Subnet 1 (10.0.0.0/18)   - Availability Zone A
├── Public Subnet 2 (10.0.64.0/18)  - Availability Zone B
├── Private Subnet 1 (10.0.128.0/18) - Availability Zone A
└── Private Subnet 2 (10.0.192.0/18) - Availability Zone B
```

#### 3. Availability Zones (AZs)

**Availability Zone** is a physically separate data center within a region.

**Why multiple AZs?**
- High availability (if one AZ fails, others continue)
- Fault tolerance

```java
Vpc vpc = Vpc.Builder.create(this, "MyVpc")
    .maxAzs(2)  // Deploy across 2 availability zones
    .build();
```

#### 4. Internet Gateway

**Internet Gateway** allows resources in public subnets to access the internet.

```
Internet
    ↓
Internet Gateway
    ↓
Public Subnet (Load Balancer)
```

#### 5. NAT Gateway

**NAT Gateway** allows resources in private subnets to access the internet (for updates, etc.) without being accessible from the internet.

```
Private Subnet (Service needs to download updates)
    ↓
NAT Gateway (in public subnet)
    ↓
Internet Gateway
    ↓
Internet
```

### Our VPC Configuration

```java
private Vpc creatVpc() {
    return Vpc.Builder
        .create(this, "PatientManagementVpc")
        .vpcName("PatientManagementVpc")
        .maxAzs(2)  // 2 availability zones for high availability
        .build();
}
```

**What CDK creates automatically:**
- ✅ VPC with CIDR block
- ✅ Public subnets (2, one per AZ)
- ✅ Private subnets (2, one per AZ)
- ✅ Internet Gateway
- ✅ NAT Gateways (one per AZ)
- ✅ Route tables
- ✅ Security groups

**Result:**
```
PatientManagementVpc (10.0.0.0/16)
├── AZ-A
│   ├── Public Subnet (10.0.0.0/18)
│   └── Private Subnet (10.0.128.0/18)
└── AZ-B
    ├── Public Subnet (10.0.64.0/18)
    └── Private Subnet (10.0.192.0/18)
```

---

## 🗄️ RDS (Relational Database Service)

### What is RDS?

**RDS (Relational Database Service)** is AWS's managed database service.

**Managed means:**
- ✅ AWS handles backups
- ✅ AWS handles updates
- ✅ AWS handles scaling
- ✅ AWS handles high availability
- ✅ You just use the database

### RDS vs Self-Managed Database

| Aspect | Self-Managed (EC2) | RDS (Managed) |
|--------|-------------------|---------------|
| **Setup** | Install PostgreSQL manually | Click button, done |
| **Backups** | You configure | Automatic |
| **Updates** | You apply | Automatic |
| **Scaling** | Manual | Easy resize |
| **High Availability** | Complex setup | Multi-AZ option |
| **Monitoring** | Setup CloudWatch | Built-in |
| **Cost** | Lower | Higher (but saves time) |

**We use RDS because:**
- Focus on application, not database management
- Automatic backups and updates
- Easy to scale
- High availability built-in

### Creating RDS Instances

**Our code creates 2 PostgreSQL databases:**

```java
// Database for auth-service
DatabaseInstance authServiceDb =
    createDatabases("AuthServiceDB", "auth-service-db");

// Database for patient-service
DatabaseInstance patientServiceDb =
    createDatabases("PatientServiceDB", "patient-service-db");
```

**Implementation:**

```java
private DatabaseInstance createDatabases(String id, String dbName) {
    return DatabaseInstance.Builder
        .create(this, id)
        .engine(DatabaseInstanceEngine.postgres(
            PostgresInstanceEngineProps.builder()
                .version(PostgresEngineVersion.VER_17_2)  // PostgreSQL 17.2
                .build()))
        .vpc(this.vpc)                                    // Deploy in our VPC
        .instanceIdentifier(dbName)                       // Database name
        .instanceType(InstanceType.of(
            InstanceClass.BURSTABLE3,                     // t3 instance class
            InstanceSize.MICRO))                          // micro size (cheap)
        .allocatedStorage(20)                             // 20 GB storage
        .credentials(Credentials.fromGeneratedSecret("JalDani"))  // Auto-generate password
        .databaseName(dbName)
        .removalPolicy(RemovalPolicy.DESTROY)             // Delete when stack deleted
        .build();
}

```

### RDS Configuration Breakdown

**Let's understand each property:**

#### 1. Engine

```java
.engine(DatabaseInstanceEngine.postgres(
    PostgresInstanceEngineProps.builder()
        .version(PostgresEngineVersion.VER_17_2)
        .build()))
```

**What it does:** Specifies database type and version
- We use PostgreSQL 17.2
- Other options: MySQL, MariaDB, Oracle, SQL Server

#### 2. VPC

```java
.vpc(this.vpc)
```

**What it does:** Deploys database in our VPC (private network)
- Database is not accessible from internet
- Only services in same VPC can connect

#### 3. Instance Type

```java
.instanceType(InstanceType.of(InstanceClass.BURSTABLE3, InstanceSize.MICRO))
```

**What it does:** Specifies compute power
- `BURSTABLE3` = t3 instance family (cost-effective)
- `MICRO` = Smallest size (1 vCPU, 1 GB RAM)
- Good for development/testing

**Instance types:**
| Type | vCPU | RAM | Use Case |
|------|------|-----|----------|
| t3.micro | 2 | 1 GB | Dev/test |
| t3.small | 2 | 2 GB | Small apps |
| t3.medium | 2 | 4 GB | Medium apps |
| m5.large | 2 | 8 GB | Production |

#### 4. Storage

```java
.allocatedStorage(20)  // 20 GB
```

**What it does:** Specifies disk space
- 20 GB for our databases
- Can be increased later without downtime

#### 5. Credentials

```java
.credentials(Credentials.fromGeneratedSecret("JalDani"))
```

**What it does:** Creates username and auto-generates password
- Username: `JalDani`
- Password: Auto-generated, stored in AWS Secrets Manager
- Services retrieve password from Secrets Manager

#### 6. Removal Policy

```java
.removalPolicy(RemovalPolicy.DESTROY)
```

**What it does:** Defines what happens when stack is deleted
- `DESTROY` = Delete database when stack deleted
- `RETAIN` = Keep database even after stack deleted

**⚠️ Warning:** Use `DESTROY` only for dev/test!

### Database Connection

**How services connect to RDS:**

```java
// In createFargateService method
if(db != null){
    envVars.put("SPRING_DATASOURCE_URL",
        "jdbc:postgresql://%s:%s/%s-db".formatted(
            db.getDbInstanceEndpointAddress(),  // Database host
            db.getInstanceEndpoint().getPort(), // Database port (5432)
            imageName                           // Database name
        ));
    envVars.put("SPRING_DATASOURCE_USERNAME", "JalDani");
    envVars.put("SPRING_DATASOURCE_PASSWORD",
        db.getSecret().secretValueFromJson("password").toString());
}
```

**Example connection string:**
```
jdbc:postgresql://auth-service-db.abc123.us-east-1.rds.amazonaws.com:5432/auth-service-db
```

### Health Checks

**We create health checks for databases:**

```java
private CfnHealthCheck createDbHealthCheck(DatabaseInstance db, String id){
    return CfnHealthCheck.Builder
        .create(this, id)
        .healthCheckConfig(CfnHealthCheck.HealthCheckConfigProperty.builder()
            .type("TCP")                                          // TCP connection check
            .port(Token.asNumber(db.getInstanceEndpoint().getPort()))  // Port 5432
            .ipAddress(db.getDbInstanceEndpointAddress())         // Database IP
            .requestInterval(30)                                  // Check every 30 seconds
            .failureThreshold(3)                                  // Fail after 3 failures
            .build())
        .build();
}
```

**What it does:**
- Checks if database is reachable every 30 seconds
- If 3 consecutive checks fail, marks database as unhealthy
- Services wait for database to be healthy before starting

---

## 📨 MSK (Managed Streaming for Apache Kafka)

### What is MSK?

**MSK (Managed Streaming for Apache Kafka)** is AWS's managed Kafka service.

**Remember Kafka from previous services?**
- Patient Service: Kafka **Producer** (sends events)
- Analytic Service: Kafka **Consumer** (receives events)
- MSK: The Kafka **cluster** itself (runs Kafka brokers)

### MSK vs Self-Managed Kafka

| Aspect | Self-Managed | MSK (Managed) |
|--------|-------------|---------------|
| **Setup** | Install Kafka, ZooKeeper | Click button |
| **Scaling** | Manual | Easy resize |
| **Updates** | You apply | Automatic |
| **Monitoring** | Setup yourself | Built-in |
| **High Availability** | Complex setup | Multi-AZ automatic |
| **Cost** | Lower | Higher (but saves time) |

**We use MSK because:**
- No need to manage Kafka brokers
- Automatic scaling and updates
- High availability built-in
- Focus on application, not infrastructure

### Creating MSK Cluster

```java
private CfnCluster createMskCluster(){
    return CfnCluster.Builder.create(this, "MskCluster")
        .clusterName("kafka-cluster")
        .kafkaVersion("3.7.x")                    // Kafka version
        .numberOfBrokerNodes(2)                   // 2 brokers for high availability
        .brokerNodeGroupInfo(CfnCluster.BrokerNodeGroupInfoProperty.builder()
            .instanceType("kafka.m5.xlarge")      // Broker instance type
            .clientSubnets(vpc.getPublicSubnets().stream()
                .map(ISubnet::getSubnetId)
                .collect(Collectors.toList()))    // Deploy in public subnets
            .brokerAzDistribution("DEFAULT")      // Distribute across AZs
            .build())
        .build();
}
```

### MSK Configuration Breakdown

#### 1. Kafka Version

```java
.kafkaVersion("3.7.x")
```

**What it does:** Specifies Kafka version
- We use Kafka 3.7.x
- MSK handles updates within the version

#### 2. Number of Broker Nodes

```java
.numberOfBrokerNodes(2)
```

**What it does:** Specifies how many Kafka brokers
- 2 brokers = High availability
- If one broker fails, other continues
- More brokers = higher throughput

**Broker distribution:**
```
AZ-A: Broker 1
AZ-B: Broker 2
```

#### 3. Instance Type

```java
.instanceType("kafka.m5.xlarge")
```

**What it does:** Specifies compute power for brokers
- `kafka.m5.xlarge` = 4 vCPU, 16 GB RAM
- Handles moderate message throughput

**Instance types:**
| Type | vCPU | RAM | Throughput |
|------|------|-----|------------|
| kafka.t3.small | 2 | 2 GB | Low |
| kafka.m5.large | 2 | 8 GB | Medium |
| kafka.m5.xlarge | 4 | 16 GB | High |
| kafka.m5.2xlarge | 8 | 32 GB | Very High |

#### 4. Client Subnets

```java
.clientSubnets(vpc.getPublicSubnets().stream()
    .map(ISubnet::getSubnetId)
    .collect(Collectors.toList()))
```

**What it does:** Specifies where to deploy brokers
- Deploys in public subnets (for this example)
- Production: Use private subnets

### How Services Connect to MSK

**Environment variable for services:**

```java
envVars.put("SPRING_KAFKA_BOOTSTRAP_SERVERS",
    "localhost:localstack.cloud:4510, " +
    "localhost:localstack.cloud:4511, " +
    "localhost:localstack.cloud:4512");
```

**What it does:**
- Tells services where to find Kafka brokers
- Multiple addresses for high availability
- If one broker down, use another

---

## 🐳 ECS (Elastic Container Service)

### What is ECS?

**ECS (Elastic Container Service)** is AWS's container orchestration service.

**What is container orchestration?**
- Running multiple containers
- Managing their lifecycle (start, stop, restart)
- Load balancing between containers
- Scaling up/down based on demand
- Health monitoring

**Think of it like:**
- Docker runs one container
- ECS runs and manages many containers

### ECS vs Other Orchestration Tools

| Tool | Provider | Complexity | Use Case |
|------|----------|------------|----------|
| **ECS** | AWS | Low | AWS-only, simple |
| **Kubernetes** | Open source | High | Multi-cloud, complex |
| **Docker Swarm** | Docker | Medium | Simple clustering |
| **Nomad** | HashiCorp | Medium | Multi-cloud |

**We use ECS because:**
- Simple to use
- Deep AWS integration
- No need to manage control plane
- Cost-effective

### ECS Components

#### 1. Cluster

**Cluster** is a logical grouping of services and tasks.

```java
private Cluster createEcsCluster() {
    return Cluster.Builder.create(this, "PatientManagamentCluster")
        .clusterName("PatientManagementCluster")
        .vpc(this.vpc)
        .defaultCloudMapNamespace(CloudMapNamespaceOptions.builder()
            .name("patient-management-local")
            .build())
        .build();
}
```

**What it does:**
- Creates a cluster in our VPC
- Sets up service discovery (Cloud Map)
- All our services run in this cluster

#### 2. Task Definition

**Task Definition** is a blueprint for running a container.

**Defines:**
- Which Docker image to use
- How much CPU and memory
- Environment variables
- Port mappings
- Logging configuration

**Example:**
```java
FargateTaskDefinition taskDefinition =
    FargateTaskDefinition.Builder.create(this, "AuthServiceTask")
        .memoryLimitMiB(512)  // 512 MB RAM
        .cpu(256)             // 0.25 vCPU
        .build();
```

#### 3. Container Definition

**Container Definition** specifies the Docker container details.

```java
ContainerDefinitionOptions containerOptions =
    ContainerDefinitionOptions.builder()
        .image(ContainerImage.fromRegistry("auth-service"))  // Docker image
        .portMappings(...)                                   // Ports to expose
        .environment(...)                                    // Environment variables
        .logging(...)                                        // Logging configuration
        .build();

taskDefinition.addContainer("auth-service-container", containerOptions);
```

#### 4. Service

**Service** ensures desired number of tasks are running.

```java
FargateService.Builder.create(this, "AuthService")
    .cluster(this.ecsCluster)
    .taskDefinition(taskDefinition)
    .serviceName("auth-service")
    .build();
```

**What it does:**
- Runs task definition
- Maintains desired count (restarts if crashes)
- Integrates with load balancer

### Service Discovery (Cloud Map)

**Cloud Map** allows services to find each other by name.

```java
.defaultCloudMapNamespace(CloudMapNamespaceOptions.builder()
    .name("patient-management-local")
    .build())
```

**How it works:**
```
Patient Service wants to call Auth Service:
1. Looks up "auth-service.patient-management-local"
2. Cloud Map returns IP address
3. Patient Service connects to Auth Service
```

**Without Cloud Map:**
- Need to hardcode IP addresses
- IP changes when container restarts
- Hard to manage

**With Cloud Map:**
- Use service names
- Automatic DNS updates
- Easy service-to-service communication

---

## 🚀 Fargate (Serverless Containers)

### What is Fargate?

**Fargate** is a serverless compute engine for containers.

**Serverless means:**
- No servers to manage
- No EC2 instances to provision
- AWS handles infrastructure
- You just run containers

### ECS Launch Types

**ECS has 2 launch types:**

#### 1. EC2 Launch Type

```
You manage:
├── EC2 instances
├── Scaling
├── Patching
├── Security
└── Capacity planning

ECS manages:
└── Container orchestration
```

#### 2. Fargate Launch Type (What we use)

```
You manage:
└── Container configuration

AWS manages:
├── Servers
├── Scaling
├── Patching
├── Security
└── Capacity planning
```

### Fargate vs EC2 Launch Type

| Aspect | EC2 Launch Type | Fargate |
|--------|----------------|---------|
| **Server Management** | You manage EC2 instances | AWS manages |
| **Scaling** | Manual instance scaling | Automatic |
| **Pricing** | Pay for EC2 instances | Pay for container resources |
| **Flexibility** | More control | Less control |
| **Complexity** | Higher | Lower |
| **Use Case** | Large scale, custom needs | Simple, serverless |

**We use Fargate because:**
- No server management
- Automatic scaling
- Pay only for what you use
- Perfect for microservices

### Creating Fargate Services

**Our method creates Fargate services for all microservices:**

```java
private FargateService createFargateService(
    String id,                          // Service ID
    String imageName,                   // Docker image name
    List<Integer> ports,                // Ports to expose
    DatabaseInstance db,                // Database (optional)
    Map<String, String> additionalEnvVars) {  // Extra env vars (optional)

    // 1. Create task definition
    FargateTaskDefinition taskDefinition =
        FargateTaskDefinition.Builder.create(this, id + "Task")
            .memoryLimitMiB(512)  // 512 MB RAM
            .cpu(256)             // 0.25 vCPU (256 = 0.25, 512 = 0.5, 1024 = 1)
            .build();

    // 2. Create container definition
    ContainerDefinitionOptions containerOptions = ...

    // 3. Add container to task
    taskDefinition.addContainer(imageName + "Container", containerOptions.build());

    // 4. Create Fargate service
    return FargateService.Builder.create(this, id)
        .cluster(this.ecsCluster)
        .taskDefinition(taskDefinition)
        .assignPublicIp(false)  // No public IP (private subnet)
        .serviceName(imageName)
        .build();
}
```


### Fargate Task Resources

**CPU and Memory combinations:**

| CPU | Memory Options |
|-----|----------------|
| 256 (0.25 vCPU) | 512 MB, 1 GB, 2 GB |
| 512 (0.5 vCPU) | 1 GB, 2 GB, 3 GB, 4 GB |
| 1024 (1 vCPU) | 2 GB, 3 GB, 4 GB, 5 GB, 6 GB, 7 GB, 8 GB |
| 2048 (2 vCPU) | 4 GB to 16 GB |
| 4096 (4 vCPU) | 8 GB to 30 GB |

**Our configuration:**
- CPU: 256 (0.25 vCPU)
- Memory: 512 MB
- Good for lightweight microservices

### Container Configuration

**Port mappings:**

```java
.portMappings(ports.stream()
    .map(port -> PortMapping.builder()
        .containerPort(port)  // Port inside container
        .hostPort(port)       // Port on host
        .protocol(Protocol.TCP)
        .build())
    .toList())
```

**Example for auth-service:**
- Container port: 4005
- Host port: 4005
- Protocol: TCP

**Example for billing-service (multiple ports):**
- Port 4001 (HTTP)
- Port 9001 (gRPC)

### Environment Variables

**We inject environment variables into containers:**

```java
Map<String, String> envVars = new HashMap<>();

// Kafka configuration (all services)
envVars.put("SPRING_KAFKA_BOOTSTRAP_SERVERS",
    "localhost:localstack.cloud:4510, " +
    "localhost:localstack.cloud:4511, " +
    "localhost:localstack.cloud:4512");

// Database configuration (if service needs database)
if(db != null){
    envVars.put("SPRING_DATASOURCE_URL", "jdbc:postgresql://...");
    envVars.put("SPRING_DATASOURCE_USERNAME", "JalDani");
    envVars.put("SPRING_DATASOURCE_PASSWORD", db.getSecret()...);
    envVars.put("SPRING_JPA_DDL_AUTO", "update");
}

// Additional service-specific variables
if(additionalEnvVars != null) {
    envVars.putAll(additionalEnvVars);
}

containerOptions.environment(envVars);
```

**Example for patient-service:**
```java
Map.of(
    "BILLING_SERVICE_ADDRESS", "host.docker.internal",
    "BILLING_SERVICE_GRPC_PORT", "9001"
)
```

### Logging Configuration

**All containers send logs to CloudWatch:**

```java
.logging(LogDriver.awsLogs(AwsLogDriverProps.builder()
    .logGroup(LogGroup.Builder.create(this, id + "LogGroup")
        .logGroupName("/ecs/" + imageName)
        .removalPolicy(RemovalPolicy.DESTROY)
        .retention(RetentionDays.ONE_DAY)  // Keep logs for 1 day
        .build())
    .streamPrefix(imageName)
    .build()))
```

**What it does:**
- Creates CloudWatch log group for each service
- Logs are accessible in AWS Console
- Retention: 1 day (configurable)

**Log group names:**
- `/ecs/auth-service`
- `/ecs/patient-service`
- `/ecs/billing-service`
- `/ecs/analytic-service`
- `/ecs/api-gateway`

### Service Dependencies

**We define dependencies between services:**

```java
// Auth service depends on database
authService.getNode().addDependency(authServiceDb);
authService.getNode().addDependency(authServiceHealthCheck);

// Patient service depends on database, billing service, and Kafka
patientService.getNode().addDependency(patientServiceDb);
patientService.getNode().addDependency(patientServiceHealthCheck);
patientService.getNode().addDependency(billingService);
patientService.getNode().addDependency(mskCluster);

// Analytic service depends on Kafka
analyticService.getNode().addDependency(mskCluster);
```

**What it does:**
- Ensures resources are created in correct order
- Database created before service
- Kafka cluster created before consumers
- Prevents startup failures

**Deployment order:**
```
1. VPC
2. RDS Databases
3. Database Health Checks
4. MSK Cluster
5. ECS Cluster
6. Billing Service (no dependencies)
7. Auth Service (depends on auth DB)
8. Patient Service (depends on patient DB, billing service, MSK)
9. Analytic Service (depends on MSK)
10. API Gateway (depends on all services)
```

---

## ⚖️ Application Load Balancer

### What is an Application Load Balancer (ALB)?

**Application Load Balancer** distributes incoming traffic across multiple targets (containers).

**Why do we need it?**
- Single entry point for clients
- Distributes load across multiple containers
- Health checks (removes unhealthy containers)
- SSL/TLS termination
- Path-based routing

### ALB for API Gateway

**We create an ALB specifically for the API Gateway:**

```java
ApplicationLoadBalancedFargateService apiGateway =
    ApplicationLoadBalancedFargateService.Builder.create(this, "ApiGatewayService")
        .cluster(this.ecsCluster)
        .serviceName("api-gateway")
        .taskDefinition(taskDefinition)
        .desiredCount(1)                          // Run 1 instance
        .healthCheckGracePeriod(Duration.seconds(60))  // Wait 60s before health checks
        .build();
```

**What it creates:**
- Application Load Balancer
- Target Group (points to API Gateway containers)
- Listener (port 80)
- Security Groups
- Health checks

### How ALB Works

```
Client Request
    ↓
Application Load Balancer (Public IP)
    ↓
Target Group
    ├── API Gateway Container 1 (if scaled)
    ├── API Gateway Container 2 (if scaled)
    └── API Gateway Container 3 (if scaled)
```

**Load balancing algorithms:**
- Round robin (default)
- Least outstanding requests
- Weighted random

### Health Checks

**ALB performs health checks:**

```java
.healthCheckGracePeriod(Duration.seconds(60))
```

**What it does:**
- Waits 60 seconds after container starts
- Then sends health check requests
- If container unhealthy, stops sending traffic
- If container healthy, resumes traffic

**Health check configuration (automatic):**
- Path: `/` (root)
- Interval: 30 seconds
- Timeout: 5 seconds
- Healthy threshold: 2 consecutive successes
- Unhealthy threshold: 2 consecutive failures

### Why Only API Gateway Has ALB?

**API Gateway:**
- ✅ Has ALB (public-facing)
- Clients connect from internet
- Needs public IP and load balancing

**Other Services:**
- ❌ No ALB (internal)
- Only accessed by other services in VPC
- Use service discovery (Cloud Map)

---

## 📜 CloudFormation

### What is CloudFormation?

**CloudFormation** is AWS's infrastructure as code service using JSON/YAML templates.

**How CDK and CloudFormation relate:**

```
CDK Code (Java)
    ↓
CDK Synthesize
    ↓
CloudFormation Template (JSON)
    ↓
CloudFormation Deploy
    ↓
AWS Resources
```

### CDK Synthesis

**When we run our CDK app:**

```java
public static void main(String[] args) {
    App app = new App(AppProps.builder().outdir("./cdk.out").build());
    new LocalStack(app, "LocalStack", props);
    app.synth();  // ⭐ Synthesizes CloudFormation template
}
```

**Output:**
- `cdk.out/LocalStack.template.json` - CloudFormation template
- `cdk.out/manifest.json` - Metadata
- `cdk.out/tree.json` - Resource tree

### CloudFormation Template

**Example snippet from generated template:**

```json
{
  "Resources": {
    "PatientManagementVpcF1F9209A": {
      "Type": "AWS::EC2::VPC",
      "Properties": {
        "CidrBlock": "10.0.0.0/16",
        "EnableDnsHostnames": true,
        "EnableDnsSupport": true,
        "Tags": [
          {
            "Key": "Name",
            "Value": "PatientManagementVpc"
          }
        ]
      }
    },
    "AuthServiceDB": {
      "Type": "AWS::RDS::DBInstance",
      "Properties": {
        "Engine": "postgres",
        "EngineVersion": "17.2",
        "DBInstanceClass": "db.t3.micro",
        "AllocatedStorage": "20"
      }
    }
  }
}
```

**What it contains:**
- All AWS resources
- Resource properties
- Dependencies
- Outputs

### Deploying with CloudFormation

**Our deployment script:**

```bash
#!/bin/bash

# Deploy CloudFormation stack
aws --endpoint-url=http://localhost:4566 cloudformation deploy \
    --stack-name patient-management \
    --template-file "./cdk.out/LocalStack.template.json"

# Get load balancer DNS name
aws --endpoint-url=http://localhost:4566 elbv2 describe-load-balancers \
    --query "LoadBalancers[0].DNSName" \
    --output text
```

**What it does:**
1. Deploys CloudFormation template to LocalStack (local AWS)
2. Creates all resources defined in template
3. Outputs load balancer DNS name

### CloudFormation Stack

**Stack** is a collection of AWS resources managed as a single unit.

**Operations:**
- **Create** - Deploy all resources
- **Update** - Modify existing resources
- **Delete** - Remove all resources

**Benefits:**
- All-or-nothing deployment
- Rollback on failure
- Change sets (preview changes)
- Drift detection (detect manual changes)

---

## 🔄 Complete Deployment Flow

### End-to-End Deployment Process

**Step-by-step from code to running system:**

```
Step 1: Write CDK Code
┌─────────────────────────────────────┐
│ LocalStack.java                     │
│ - Define VPC                        │
│ - Define RDS                        │
│ - Define MSK                        │
│ - Define ECS/Fargate                │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 2: Run CDK App
┌─────────────────────────────────────┐
│ mvn exec:java                       │
│ - Executes main() method            │
│ - Creates App and Stack             │
│ - Calls app.synth()                 │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 3: CDK Synthesizes CloudFormation Template
┌─────────────────────────────────────┐
│ cdk.out/LocalStack.template.json    │
│ - JSON template with all resources  │
│ - ~2000 lines of CloudFormation     │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 4: Deploy to AWS (or LocalStack)
┌─────────────────────────────────────┐
│ ./localstack-deploy.sh              │
│ - Runs CloudFormation deploy        │
│ - Creates all AWS resources         │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 5: CloudFormation Creates Resources
┌─────────────────────────────────────┐
│ 1. VPC and Subnets                  │
│ 2. Internet Gateway, NAT Gateway    │
│ 3. RDS Databases (2)                │
│ 4. MSK Cluster                      │
│ 5. ECS Cluster                      │
│ 6. Fargate Services (5)             │
│ 7. Application Load Balancer        │
│ 8. CloudWatch Log Groups            │
│ 9. Security Groups                  │
│ 10. Service Discovery (Cloud Map)   │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 6: Services Start Running
┌─────────────────────────────────────┐
│ ✅ Auth Service (4005)              │
│ ✅ Patient Service (4000)           │
│ ✅ Billing Service (4001, 9001)     │
│ ✅ Analytic Service (4002)          │
│ ✅ API Gateway (4004)               │
└─────────────────┬───────────────────┘
                  │
                  ↓
Step 7: System Ready
┌─────────────────────────────────────┐
│ Load Balancer DNS:                  │
│ http://alb-123.us-east-1.elb.aws... │
│                                     │
│ Clients can now access the system!  │
└─────────────────────────────────────┘
```

### Resource Creation Timeline

**Approximate time for each step:**

```
0:00 - Start deployment
0:30 - VPC created
1:00 - Subnets and gateways created
2:00 - RDS databases starting (slow!)
5:00 - RDS databases ready
3:00 - MSK cluster starting
6:00 - MSK cluster ready
6:30 - ECS cluster created
7:00 - Fargate services starting
8:00 - Containers pulling images
9:00 - Containers starting
10:00 - Health checks passing
11:00 - Load balancer ready
12:00 - System fully operational ✅
```

**Total time: ~12 minutes**

### Architecture Diagram

**Complete deployed system:**

```
┌─────────────────────────────────────────────────────────────────┐
│                         AWS Cloud                               │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │              VPC (10.0.0.0/16)                            │ │
│  │                                                           │ │
│  │  ┌─────────────────────┐  ┌─────────────────────┐        │ │
│  │  │  Public Subnet      │  │  Private Subnet     │        │ │
│  │  │  (10.0.0.0/18)      │  │  (10.0.128.0/18)    │        │ │
│  │  │                     │  │                     │        │ │
│  │  │  ┌──────────────┐   │  │  ┌──────────────┐  │        │ │
│  │  │  │     ALB      │   │  │  │ Auth Service │  │        │ │
│  │  │  │   (Port 80)  │───┼──┼─▶│  (Port 4005) │  │        │ │
│  │  │  └──────────────┘   │  │  └──────┬───────┘  │        │ │
│  │  │         │           │  │         │          │        │ │
│  │  │         │           │  │         ↓          │        │ │
│  │  │         │           │  │  ┌──────────────┐  │        │ │
│  │  │         │           │  │  │  Auth DB     │  │        │ │
│  │  │         │           │  │  │ (PostgreSQL) │  │        │ │
│  │  │         │           │  │  └──────────────┘  │        │ │
│  │  │         │           │  │                     │        │ │
│  │  │         ↓           │  │  ┌──────────────┐  │        │ │
│  │  │  ┌──────────────┐   │  │  │Patient Service│ │        │ │
│  │  │  │ API Gateway  │───┼──┼─▶│  (Port 4000) │  │        │ │
│  │  │  │  (Port 4004) │   │  │  └──────┬───────┘  │        │ │
│  │  │  └──────────────┘   │  │         │          │        │ │
│  │  │                     │  │         ↓          │        │ │
│  │  │                     │  │  ┌──────────────┐  │        │ │
│  │  │                     │  │  │  Patient DB  │  │        │ │
│  │  │                     │  │  │ (PostgreSQL) │  │        │ │
│  │  │                     │  │  └──────────────┘  │        │ │
│  │  │                     │  │                     │        │ │
│  │  │                     │  │  ┌──────────────┐  │        │ │
│  │  │                     │  │  │Billing Service│ │        │ │
│  │  │                     │  │  │(4001, 9001)  │  │        │ │
│  │  │                     │  │  └──────────────┘  │        │ │
│  │  │                     │  │                     │        │ │
│  │  │                     │  │  ┌──────────────┐  │        │ │
│  │  │                     │  │  │Analytic Svc  │  │        │ │
│  │  │                     │  │  │  (Port 4002) │  │        │ │
│  │  │                     │  │  └──────────────┘  │        │ │
│  │  │                     │  │                     │        │ │
│  │  │  ┌──────────────┐   │  │  ┌──────────────┐  │        │ │
│  │  │  │ MSK Cluster  │   │  │  │ MSK Cluster  │  │        │ │
│  │  │  │  Broker 1    │   │  │  │  Broker 2    │  │        │ │
│  │  │  └──────────────┘   │  │  └──────────────┘  │        │ │
│  │  │                     │  │                     │        │ │
│  │  └─────────────────────┘  └─────────────────────┘        │ │
│  │                                                           │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘

Internet
    ↓
Application Load Balancer
    ↓
API Gateway
    ↓
┌─────────┬─────────┬─────────┐
│         │         │         │
↓         ↓         ↓         ↓
Auth    Patient  Billing  Analytic
Service Service  Service  Service
```

### Request Flow Through Deployed System

**Example: Client creates a patient**

```
1. Client sends request
   POST http://alb-123.us-east-1.elb.amazonaws.com/api/patients
   Authorization: Bearer <token>

2. ALB receives request
   - Forwards to API Gateway container

3. API Gateway (Port 4004)
   - Matches route: /api/patients/**
   - Applies JwtValidation filter
   - Calls Auth Service to validate token

4. Auth Service (Port 4005)
   - Validates JWT
   - Queries Auth DB (PostgreSQL)
   - Returns 200 OK

5. API Gateway forwards to Patient Service
   - Strips /api prefix
   - Forwards to http://patient-service:4000/patients

6. Patient Service (Port 4000)
   - Saves patient to Patient DB (PostgreSQL)
   - Publishes event to MSK (Kafka)
   - Calls Billing Service via gRPC

7. Billing Service (Port 9001 gRPC)
   - Processes billing
   - Returns response

8. Analytic Service (Port 4002)
   - Consumes event from MSK
   - Processes analytics

9. Patient Service returns response
   - Response flows back through API Gateway
   - API Gateway returns to ALB
   - ALB returns to client

10. Client receives response
    201 Created
    { "id": 1, "name": "John Doe", ... }
```

---

## 🎓 Key Learning Points

### 1. Infrastructure as Code (IaC)
- Define infrastructure in code, not manual clicks
- Version controlled, reproducible, shareable
- Tools: AWS CDK, Terraform, CloudFormation

### 2. AWS CDK
- Write infrastructure in Java (or TypeScript, Python)
- Type-safe, reusable components
- Synthesizes to CloudFormation templates
- Hierarchy: App → Stack → Constructs

### 3. VPC (Virtual Private Cloud)
- Isolated network in AWS
- Public subnets (internet-accessible) and private subnets (protected)
- Multiple availability zones for high availability
- Internet Gateway, NAT Gateway for connectivity

### 4. RDS (Relational Database Service)
- Managed PostgreSQL databases
- Automatic backups, updates, scaling
- Deployed in VPC for security
- Health checks ensure availability

### 5. MSK (Managed Streaming for Apache Kafka)
- Managed Kafka cluster
- Multiple brokers across availability zones
- Handles event streaming between services
- No need to manage Kafka infrastructure

### 6. ECS (Elastic Container Service)
- Container orchestration service
- Manages lifecycle of containers
- Service discovery with Cloud Map
- Integrates with load balancers

### 7. Fargate (Serverless Containers)
- Run containers without managing servers
- Pay only for container resources
- Automatic scaling
- Perfect for microservices

### 8. Application Load Balancer
- Distributes traffic across containers
- Health checks and automatic failover
- Single entry point for clients
- SSL/TLS termination

### 9. CloudFormation
- AWS's infrastructure as code service
- JSON/YAML templates
- Stack-based deployment (all-or-nothing)
- Rollback on failure

### 10. Service Dependencies
- Define resource creation order
- Ensures databases ready before services
- Prevents startup failures
- Explicit dependency graph

---

## 📊 Comparison Summary

### All Services Documented

| Service | Lines | Focus Area | Key Technologies |
|---------|-------|------------|------------------|
| **Patient Service** | 1,178 | Business logic | Spring Boot, JPA, Kafka Producer, gRPC Client |
| **Auth Service** | 1,047 | Security | JWT, BCrypt, Spring Security |
| **Billing Service** | 1,046 | gRPC Server | @GrpcService, StreamObserver, Dual ports |
| **Analytic Service** | 1,136 | Event Processing | Kafka Consumer, @KafkaListener |
| **API Gateway** | 1,173 | Routing | Spring Cloud Gateway, WebFlux, Reactive |
| **Infrastructure** | ~1,200 | Cloud Deployment | AWS CDK, ECS, Fargate, RDS, MSK |

### Technology Stack

| Layer | Technology | Purpose |
|-------|------------|---------|
| **Cloud** | AWS | Cloud provider |
| **IaC** | AWS CDK | Infrastructure as code |
| **Networking** | VPC | Network isolation |
| **Database** | RDS (PostgreSQL) | Managed databases |
| **Messaging** | MSK (Kafka) | Event streaming |
| **Orchestration** | ECS | Container management |
| **Compute** | Fargate | Serverless containers |
| **Load Balancing** | ALB | Traffic distribution |
| **Logging** | CloudWatch | Centralized logs |
| **Service Discovery** | Cloud Map | Service-to-service communication |

---

## 🎉 Congratulations!

You now understand:
- ✅ Infrastructure as Code (IaC) and its benefits
- ✅ AWS CDK for defining infrastructure in Java
- ✅ VPC for network isolation and security
- ✅ RDS for managed PostgreSQL databases
- ✅ MSK for managed Kafka clusters
- ✅ ECS for container orchestration
- ✅ Fargate for serverless container execution
- ✅ Application Load Balancer for traffic distribution
- ✅ CloudFormation for deploying infrastructure
- ✅ Complete deployment flow from code to running system

**You've completed all 6 services!**

1. ✅ Patient Service - Business logic, Kafka Producer, gRPC Client
2. ✅ Auth Service - JWT authentication, Spring Security
3. ✅ Billing Service - gRPC Server implementation
4. ✅ Analytic Service - Kafka Consumer, event processing
5. ✅ API Gateway - Reactive routing and filtering
6. ✅ Infrastructure - AWS cloud deployment

**Next Steps:**
- Deploy the system to real AWS (not just LocalStack)
- Explore monitoring with CloudWatch
- Add auto-scaling policies
- Implement CI/CD pipelines
- Learn about AWS best practices and Well-Architected Framework

**You're now ready to build and deploy production-grade microservices on AWS!** 🚀

**What it does:** Container for all your stacks.

#### 2. Stack

**Stack** is a unit of deployment (collection of AWS resources).

```java
public class LocalStack extends Stack {
    public LocalStack(App scope, String id, StackProps props) {
        super(scope, id, props);
        // Define resources here
    }
}
```

**What it does:** Groups related resources together.

#### 3. Construct

**Construct** is a cloud component (VPC, Database, Service, etc.).

```java
Vpc vpc = Vpc.Builder.create(this, "MyVpc").build();
```

**What it does:** Represents a single AWS resource or group of resources.

### CDK Hierarchy

```
App (Root)
 └── Stack (Deployment unit)
      ├── Construct (VPC)
      ├── Construct (Database)
      ├── Construct (ECS Cluster)
      └── Construct (Fargate Service)
```


