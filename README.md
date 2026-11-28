# BankCore — Digital Banking & Transaction Management System

> **Note:** BankCore uses fictional customer accounts and simulated money only. It does not connect to real banking or payment systems.

## Tech Stack

- **Backend:** Java 21, Spring Boot 3.x, Spring Data JPA, Hibernate, Flyway, Spring Boot Actuator, Maven
- **Database:** PostgreSQL 16 (via Docker Compose)
- **Frontend:** React 19, TypeScript, Vite
- **CI:** GitHub Actions

## Project Structure

```text
digital-banking-system/
├── backend/          # Spring Boot 3.x REST API & Flyway migrations
├── frontend/         # React + TypeScript (Vite) web application
├── infra/            # Docker Compose for local PostgreSQL
├── docs/             # Architecture & design documentation
├── .github/          # GitHub Actions CI workflows
└── .env.example      # Environment variable template
```

## Prerequisites

- Java 21+
- Node.js 20+ & npm
- Docker & Docker Compose
- Maven (or use the Maven Wrapper `./mvnw` / `mvnw.cmd` in `backend/`)

## Quick Start

### 1. Configure Environment Variables

Copy `.env.example` to `.env` at the repository root (or export the variables in your shell):

```bash
cp .env.example .env
```

### 2. Start PostgreSQL

```bash
docker compose -f infra/docker-compose.yml up -d
```

### 3. Run the Backend

```bash
cd backend
./mvnw spring-boot:run   # On Windows PowerShell: .\mvnw.cmd spring-boot:run
```

The backend runs on `http://localhost:8080`.

- Health endpoint: `GET http://localhost:8080/api/v1/health`
- Actuator health: `GET http://localhost:8080/actuator/health`

### 4. Run the Frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend runs on `http://localhost:5173`.
