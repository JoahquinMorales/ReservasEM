# Backend Portable • ReservasEM (Spring Boot 3 + PostgreSQL)

Microservicio REST portable para la sincronización bidireccional en tiempo real entre múltiples teléfonos Android (Cadetes/Estudiantes y Administradores).

## 1. Ejecución Local (Wi-Fi con Docker + PostgreSQL)
```bash
cd backend-reservasem
docker compose up --build
```
El servicio queda escuchando en `http://0.0.0.0:8080` (verificable en `http://localhost:8080/actuator/health`).

### Alternativa local sin Docker (Perfil H2 embebido)
```bash
cd backend-reservasem
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

## 2. Despliegue en Nube Gratuita (Render / Railway)
1. Crear base de datos **PostgreSQL** en Render o Railway.
2. Crear un **Web Service** apuntando a este repositorio con Root Directory `backend-reservasem` y entorno **Docker**.
3. Configurar las variables de entorno (ver `.env.example`):
   - `SPRING_DATASOURCE_URL` (`jdbc:postgresql://HOST:5432/DB`)
   - `SPRING_DATASOURCE_USERNAME`
   - `SPRING_DATASOURCE_PASSWORD`
   - `SPRING_JPA_HIBERNATE_DDL_AUTO=update`
4. Render/Railway inyectan `PORT` automáticamente. Health Check Path: `/actuator/health`.

## 3. Migración a Servidor On-Premise / Nube de la Escuela Militar
Solo requiere copiar el archivo `.env` apuntando al PostgreSQL institucional y ejecutar:
```bash
docker compose up -d --build
```
Sin modificar una sola línea de código.
