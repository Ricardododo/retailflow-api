# RetailFlow API

**RetailFlow API** is a RESTful backend application designed to manage retail operations, including products, categories, inventory, customers and orders.

The project is planned to be built with Java 21 and Spring Boot, following clean code principles and a pragmatic Hexagonal Architecture approach.

## Project Status

🟢 **Technical foundation completed — ready for functional development**

The project is currently in the planning and preparation phase. Requirements, business rules and repository organization are being defined before implementation begins.

## Project Goal

The goal of RetailFlow API is to provide a centralized backend solution for managing the main operations of a retail business.

The API aims to simplify product and inventory management, customer registration and order processing through a structured REST interface.

The project also focuses on applying professional backend development practices, including modular architecture, data validation, security, automated testing and API documentation.

## Planned Features

The API is planned to include the following features:

- **Product Management:** Create, retrieve, update and manage products.
- **Category Management:** Organize products into categories.
- **Inventory Management:** Track stock levels, stock movements and product reservations.
- **Customer Management:** Register and manage customer information.
- **Order Management:** Create, retrieve, confirm and cancel customer orders.
- **Authentication and Authorization:** Secure API access using API Keys and JWT-based authentication.
- **Data Import and Export:** Import and export company data using JSON files.

## Tech Stack

The project uses the following technologies and tools:

- **Language:** Java 21
- **Framework:** Spring Boot
- **Database:** PostgreSQL
- **Architecture:** Hexagonal Architecture
- **Build Tool:** Maven
- **Testing:** JUnit 5 and Mockito
- **API Documentation:** OpenAPI and Swagger
- **Version Control:** Git and GitHub
- **Persistence:** Spring Data JPA and Hibernate
- **Database Migrations:** Flyway
- **Containerization:** Docker and Docker Compose

## Local Setup

Prerequisites: Java 21, Docker Desktop and Maven (the Maven wrapper is included).

1. Create your local environment file (it is ignored by Git):

   ```powershell
   Copy-Item .env.example .env
   ```

2. Set your own value for `DB_PASSWORD` in `.env`.

3. Start PostgreSQL:

   ```powershell
   docker compose up -d
   ```

4. Start the API:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
5. Check PostgreSQL status:

   ```powershell
   docker compose ps
   ```
6. Stop PostgreSQL:

   ```powershell
   docker compose down
   ```
   
Docker Compose and Spring Boot both read the same `.env` file, so the credentials always match. In production, provide `DB_PASSWORD` as a real environment variable instead; environment variables take precedence over `.env`.

> **Note:** `POSTGRES_PASSWORD` is only applied the first time the PostgreSQL volume is created. Changing `.env` afterwards does not change the password of an existing database.

## Environment Variables

RetailFlow API uses external environment variables to configure database credentials and connection details.

| Variable | Description | Required |
|---|---|---|
| `DB_PASSWORD` | PostgreSQL password | Yes |
| `DB_URL` | PostgreSQL JDBC connection URL (production) | Production |
| `DB_USERNAME` | PostgreSQL username (production) | Production |
| `SPRING_PROFILES_ACTIVE` | Active Spring Boot profile (`dev` or `prod`) | No |

### Spring Boot Profiles

- `dev`: Default profile for local development. Connects to the local PostgreSQL database.
- `prod`: Uses externally provided database connection details.

To activate the production profile, set `SPRING_PROFILES_ACTIVE=prod`.

Never commit `.env` or real credentials to the repository. Use `.env.example` as a reference for the required configuration.

## Architecture

The project will follow a pragmatic **Hexagonal Architecture (Ports and Adapters)** approach to separate business logic from external technologies and infrastructure.

The main objective is to achieve:

- Clear separation of responsibilities.
- Maintainable and modular code.
- Independent business logic.
- Easier unit testing.
- Reduced coupling between application layers.

## Security

The API will implement a two-layer authentication and authorization mechanism:

- **API Key Authentication:** Each company will have its own API Key to identify the organization consuming the API.
- **JWT Authentication:** Users will authenticate using JSON Web Tokens (JWT) to establish their identity and permissions.
- **Role-Based Access Control:** Access to business operations will depend on the user's role and company membership.

Sensitive credentials will be handled securely and will not be committed to the repository.

## API Documentation

The API will follow a **Contract-First** approach using the OpenAPI Specification.

The API contract will be defined in a YAML file before endpoint implementation begins.

Swagger UI will be used to visualize and explore the API documentation during development.

## Testing

The project will include automated tests to verify application behavior and business rules.

Planned testing tools:

- **JUnit 5:** Unit and integration testing.
- **Mockito:** Mocking dependencies and isolating application components.

Testing will be an essential part of the development process to ensure reliability and maintainability.

## Author

**Ricardo Hernández**

Junior Java Backend Developer.

- **GitHub:** [Ricardododo](https://github.com/Ricardododo)
- **LinkedIn:** [Ricardo Hernández](https://www.linkedin.com/in/ricardo-hernandez-fa/)
