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

- `infrastructure.adapter.in.web`: REST controllers and other inbound adapters.
- `infrastructure.adapter.out.persistence`: database and persistence adapters.
- `infrastructure.config`: technical configuration.

## 4. Dependency Rules

The architecture follows these dependency rules:

- The Domain layer must not depend on Application or Infrastructure.
- The Application layer depends on the Domain layer and its own ports.
- The Infrastructure layer implements the ports defined by the inner layers.
- Infrastructure details must not leak into business logic.
- Dependencies point towards the inner layers.

## 5. Architecture Principles

- Business logic remains independent of frameworks and databases.
- Application use cases are exposed through input ports.
- External dependencies are accessed through output ports.
- Adapters implement the communication with external systems.
- The architecture remains pragmatic and avoids unnecessary complexity.

## 6. Current Scope

This package structure establishes the technical foundation for future development.

Business entities, application use cases, REST endpoints and persistence implementations will be introduced incrementally as functional requirements are implemented.
