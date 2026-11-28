# BankCore Architecture Overview

## Current Phase: Milestone 0 — Project Foundation

- **Architecture Style:** Modular Monolith (Spring Boot 3.x)
- **Database:** PostgreSQL 16 with Flyway schema migrations (`V1__init.sql`)
- **Frontend:** React + TypeScript SPA served by Vite on port `5173`
- **CORS:** Configured in `CorsConfig` to allow local frontend requests to `/api/**`
