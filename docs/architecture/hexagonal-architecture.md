# Hexagonal Architecture — RetailFlow API

## 1. Overview

RetailFlow API follows a pragmatic Hexagonal Architecture (Ports and Adapters) approach.

The main objective is to separate business logic from technical implementation details, reducing coupling and improving maintainability and testability.

The architecture is organized into three main layers:

- Domain
- Application
- Infrastructure

## 2. Package Structure

```text
com.retailflow
├── domain
│   ├── model
│   ├── exception
│   ├── service
│   └── port
│       └── out
│
├── application
│   ├── port
│   │   ├── in
│   │   └── out
│   └── service
│
├── infrastructure
│   ├── adapter
│   │   ├── in
│   │   │   └── web
│   │   └── out
│   │       └── persistence
│   └── config
│
└── RetailflowApiApplication.java
```

## 3. Layer Responsibilities

### 3.1 Domain Layer

The Domain layer contains the core business concepts and rules of RetailFlow API.

Responsibilities:

- Define business entities and domain models.
- Encapsulate business rules.
- Define domain-specific exceptions.
- Provide domain services when business logic does not belong to a single entity.

Packages:

- `domain.model`
- `domain.exception`
- `domain.service`
- `domain.port.out`

The Domain layer must remain independent of Spring Boot, databases and infrastructure technologies.

### 3.2 Application Layer

The Application layer coordinates the execution of business use cases.

Responsibilities:

- Define the operations exposed by the application.
- Coordinate business operations.
- Define the external capabilities required by use cases.
- Orchestrate interactions between the Domain and external adapters.

Packages:

- `application.port.in`: input ports that define application use cases.
- `application.port.out`: output ports that define the external capabilities required by application services.
- `application.service`: implementations of application use cases.

Application services depend on abstractions rather than concrete infrastructure implementations.

### 3.3 Infrastructure Layer

The Infrastructure layer contains technical implementations and adapters that connect the application with external systems.

Responsibilities:

- Expose REST endpoints.
- Implement persistence operations.
- Configure technical components and frameworks.
- Connect application ports with external technologies.

Packages:

- `