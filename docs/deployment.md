# BankCore Deployment Guide

> **Disclaimer:** BankCore is a portfolio/educational application using fictional customer accounts and simulated money only.

## 1. Local Full-Stack Deployment (Docker Compose)

```powershell
# Copy environment template
cp .env.example .env

# Build and start PostgreSQL, Backend, and Frontend
docker compose -f infra/docker-compose.yml up --build -d

# Verify health
curl http://localhost:8080/api/v1/health
curl http://localhost:8080/actuator/health
```

- **Frontend:** `http://localhost:3000`
- **Backend API:** `http://localhost:8080/api/v1`

## 2. Cloud Deployment (Render Example)

1. **Managed PostgreSQL:**
   - Provision a PostgreSQL 16 instance on Render.
   - Enforce SSL connections (`?sslmode=require` in JDBC URL if connecting externally).
2. **Backend Web Service:**
   - Connect your GitHub repository, set **Root Directory** to `backend`, and **Environment** to `Docker`.
   - Set environment variables:
     - `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`
     - `JWT_SECRET` (generate a strong 256-bit Base64 secret; never commit to Git)
     - `CORS_ALLOWED_ORIGINS=https://your-frontend-domain.onrender.com`
   - Configure Health Check Path: `/actuator/health`.
3. **Frontend Static / Docker Service:**
   - Set **Root Directory** to `frontend`, **Environment** to `Docker`.
   - Set build arg `VITE_API_BASE_URL=https://your-backend-domain.onrender.com/api/v1`.
   - HTTPS is automatically provisioned by Render.

## 3. Rollback & Troubleshooting

- **Rollback:** In Render (or your container registry), redeploy the previous known-good image/commit. Note that Flyway migrations are forward-only; if a schema rollback is required, restore from the pre-deploy PostgreSQL snapshot.
- **Database Connection Errors:** Verify `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD`, and `sslmode=require`.
- **CORS Errors:** Ensure `CORS_ALLOWED_ORIGINS` exactly matches the deployed frontend origin (including `https://`).
- **Health Check Failing:** Inspect container logs (`docker compose -f infra/docker-compose.yml logs backend`) for Flyway migration or port binding errors.
