# Banking Microservices

A personal banking simulation application built using **Java 21, Spring Boot, and a microservices architecture**.

The project demonstrates backend engineering concepts such as secure authentication, account management, transaction processing, inter-service communication, database consistency, and containerized application deployment.

It is designed with an emphasis on clean code, maintainability, security, and practical implementation of production-oriented backend concepts.

## Overview

The application simulates common banking operations through independently developed microservices. It supports different user roles and provides workflows for account registration, approval, activation, money transfers, and administrative operations.

The primary objective is to apply backend development concepts in a practical application, particularly around microservices architecture, security, database transactions, concurrency control, and asynchronous communication.

## Features

### Authentication and User Management

- User registration with email OTP verification.
- JWT-based authentication and authorization.
- Role-based access control for User, Admin, and Super Admin.
- Account registration and admin approval workflow.
- Password setup and management.
- Refresh token handling using HttpOnly cookies.
- User profile management.

### Banking Operations

- Savings account creation and activation.
- PIN setup and validation.
- Money transfers between accounts.
- Balance enquiry and transaction history.
- Transaction amount and frequency limits.
- Account status validation and blocking after repeated incorrect PIN attempts.
- Admin-initiated deposits.

### Administrative Operations

- Admin approval or rejection of account registration requests.
- User management and filtering.
- Viewing user and transaction information.
- Branch management.
- Super Admin operations for creating admins and managing branches.

### Notifications

- Email OTP notifications.
- Registration confirmation emails.
- Account approval and rejection notifications.
- Transaction notifications for senders and receivers.
- Deposit confirmation notifications.
- Kafka-based asynchronous notification processing.

## Architecture

The application consists of independently developed services, each responsible for a specific business or infrastructure concern.

### Microservices

| Service | Responsibility |
|---|---|
| API Gateway | Entry point for client requests, JWT validation, and request routing. |
| Eureka Server | Service registration and discovery. |
| Authentication Service | Registration, login, authentication, and token management. |
| OTP Service | OTP generation, verification, storage, and rate limiting. |
| User Profile Service | User profile and user-related operations. |
| Branch Service | Branch information and management. |
| Banking Service | Bank accounts, deposits, money transfers, and transaction history. |
| Notification Service | Asynchronous notification processing and email delivery. |
| Common Library | Shared DTOs, exceptions, and reusable application components. |

### Architecture Diagram

```mermaid
flowchart TB
    Client["Client Application"]

    Gateway["API Gateway"]

    Eureka["Eureka Server"]

    Auth["Authentication Service"]
    OTP["OTP Service"]
    Profile["User Profile Service"]
    Branch["Branch Service"]
    Banking["Banking Service"]
    Notification["Notification Service"]

    Common["Common Library"]

    PostgreSQL[("PostgreSQL")]
    Redis[("Redis")]
    Kafka[("Apache Kafka")]

    Client --> Gateway

    Gateway --> Auth
    Gateway --> OTP
    Gateway --> Profile
    Gateway --> Branch
    Gateway --> Banking

    Auth --> OTP
    Auth --> Profile
    Auth --> Branch

    Banking --> Branch

    Auth --> Kafka
    Banking --> Kafka
    Kafka --> Notification

    Auth --> PostgreSQL
    Profile --> PostgreSQL
    Branch --> PostgreSQL
    Banking --> PostgreSQL

    Auth --> Redis
    OTP --> Redis
    Banking --> Redis

    Auth -. Registration .-> Eureka
    OTP -. Registration .-> Eureka
    Profile -. Registration .-> Eureka
    Branch -. Registration .-> Eureka
    Banking -. Registration .-> Eureka
    Gateway -. Registration .-> Eureka
    Notification -. Registration .-> Eureka

    Common -. Shared Components .-> Auth
    Common -. Shared Components .-> Banking
    Common -. Shared Components .-> Profile
    Common -. Shared Components .-> Branch
    Common -. Shared Components .-> OTP
    Common -. Shared Components .-> Notification
```

*The diagram represents the main architectural relationships. Each service maintains its own database configuration.*

### Request Flow

Client requests enter through the API Gateway. The Gateway validates JWTs and routes requests to the appropriate downstream service.

Eureka provides service discovery, while OpenFeign is used for synchronous inter-service communication. Kafka handles asynchronous event communication for notifications.

```mermaid
sequenceDiagram
    participant C as Client
    participant G as API Gateway
    participant E as Eureka
    participant S as Backend Service
    participant D as Database

    C->>G: HTTP Request + JWT
    G->>G: Validate JWT
    G->>E: Resolve Service Instance
    E-->>G: Service Address
    G->>S: Forward Request
    S->>D: Execute Database Operation
    D-->>S: Return Result
    S-->>G: Service Response
    G-->>C: HTTP Response
```

### Money Transfer Workflow

The Banking Service handles sender and receiver account operations within database transactions to maintain consistency.

```mermaid
flowchart TD
    A["Receive Transfer Request"] --> B["Validate Request and PIN"]
    B --> C["Acquire Account Locks"]
    C --> D["Validate Account Status"]
    D --> E["Check Balance and Transaction Limits"]
    E --> F["Debit Sender Account"]
    F --> G["Credit Receiver Account"]
    G --> H["Save Transaction Record"]
    H --> I["Commit Database Transaction"]
    I --> J["Publish Notification Event"]
    J --> K["Kafka"]
    K --> L["Notification Service"]
    L --> M["Send Email Notifications"]

    D -->|Invalid| X["Reject Transaction"]
    E -->|Invalid| X
```

## Technical Stack

| Category | Technologies |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.x |
| Microservices | Spring Cloud |
| API Gateway | Spring Cloud Gateway |
| Service Discovery | Netflix Eureka |
| Security | Spring Security, JWT |
| ORM | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Caching and Rate Limiting | Redis |
| Messaging | Apache Kafka |
| Service Communication | OpenFeign |
| Object Mapping | MapStruct |
| API Documentation | Springdoc OpenAPI / Swagger |
| Build Tool | Maven |
| Testing | JUnit 5, Mockito |
| Containerization | Docker, Docker Compose |

## Security and Transaction Management

Security and data consistency are important aspects of this project.

- JWT validation is handled at the API Gateway.
- The Gateway propagates authenticated user information to downstream services through trusted request headers.
- Role-based authorization is implemented using Spring Security.
- Refresh tokens are stored in HttpOnly cookies.
- OTP operations include Redis-based rate limiting.
- Passwords and account PINs are stored using password hashing.
- Money transfers are handled within database transactions.
- Pessimistic locking is used when accessing accounts during transfers.
- Accounts are locked in a consistent order to reduce the possibility of deadlocks.
- Sender and receiver account status, available balance, and transaction limits are validated before completing transfers.

The Banking Service keeps account and transaction operations together so that related balance updates and transaction records can be handled within the same database transaction.

## API Documentation

Swagger UI is integrated into the application to document and explore REST APIs.

It provides an interactive interface for viewing API endpoints, request parameters, response structures, and testing available operations.

## Testing

Unit tests have been added for important classes and methods using **JUnit 5 and Mockito**.

The testing scope includes:

- Business logic and validation.
- Authentication and authorization-related logic.
- Transaction limits and PIN validation.
- Account balance updates.
- Transaction processing.
- Exception handling and failure scenarios.
- Mocking dependencies and verifying service interactions.

## Docker Setup

The entire application can be built and run using Docker Compose.

Dockerfiles are provided for the individual services, using multi-stage builds to separate application compilation from runtime execution.

Docker Compose manages the application services and supporting infrastructure:

- PostgreSQL
- Redis
- Apache Kafka
- Eureka Server
- API Gateway
- Authentication Service
- OTP Service
- User Profile Service
- Branch Service
- Banking Service
- Notification Service

The application uses a dedicated Docker network for inter-service communication. Services communicate using their Compose service names, without requiring infrastructure ports to be published to the host.

The API Gateway is exposed as the external entry point.

## Project Structure

Each service is maintained as a separate Maven project.

```text
bank-app-microservices/
│
├── authentication/
├── banking/
├── branch/
├── common-library/
├── eureka-server/
├── gateway/
├── notification/
├── otp/
├── user-profile/
│
├── database/
│   └── init/
│
├── docker-compose.yml
├── .env
├── .dockerignore
├── .gitignore
└── README.md
```

The `common-library` module contains reusable components shared across services.

## Getting Started

### Prerequisites

Make sure the following are installed:

- Docker
- Docker Compose

For local development without Docker, you will also need:

- Java 21
- Maven

### 1. Clone the repository

```bash
git clone https://github.com/adnankppro/bank-app-microservices.git

cd bank-app-microservices
```

### 2. Configure environment variables

Create a `.env` file in the project root.

Configure the required environment variables, including:

- PostgreSQL credentials and database URLs.
- Redis host and port.
- Kafka bootstrap server.
- Eureka server URL.
- JWT secret.
- Email/SMTP configuration.

Use the appropriate Docker service names for internal container communication.

**Important:** Do not commit `.env` files containing credentials, JWT secrets, or other sensitive configuration.

### 3. Build and start the application

From the project root, run:

```bash
docker compose up -d --build
```

Docker Compose builds the application images and starts the required infrastructure and microservices.

### 4. Verify running containers

```bash
docker compose ps
```

To inspect application logs:

```bash
docker compose logs -f
```

To inspect an individual service:

```bash
docker compose logs -f banking
```

### 5. Access the API Gateway

The API Gateway is exposed on:

```text
http://localhost:8080
```

Requests to the application should be sent through the Gateway.

Eureka and the infrastructure services remain internal to the Docker network unless their ports are explicitly published.

### Stopping the application

```bash
docker compose down
```

This stops and removes the Compose containers and network while preserving named volumes.

To start the application again:

```bash
docker compose up -d
```

## Current Development Status

The core application features and backend services have been implemented.

Completed work includes:

- Microservices architecture and service discovery.
- JWT-based authentication and role-based authorization.
- Registration, OTP verification, and account approval workflows.
- Banking operations, including deposits and money transfers.
- Transaction handling with database transactions and concurrency control.
- Redis-based caching and rate limiting.
- Kafka-based asynchronous notification processing.
- Email notifications for important banking workflows.
- Swagger/OpenAPI documentation.
- Unit tests for important classes and methods using JUnit 5 and Mockito.
- Dockerfiles for individual services.
- Docker Compose setup for running the complete application and its infrastructure.

The project is maintained as a personal backend development and learning project, with a focus on applying practical Java, Spring Boot, microservices, security, and database engineering concepts.

## Author

**Adnan**

GitHub: https://github.com/adnankppro
