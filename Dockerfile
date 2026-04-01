FROM node:22-alpine AS frontend-build
WORKDIR /app

COPY frontend/package*.json ./frontend/
RUN cd frontend && npm ci

COPY frontend ./frontend
COPY src/main/resources ./src/main/resources
RUN cd frontend && npm run build

FROM maven:3.9.9-eclipse-temurin-21 AS backend-build
WORKDIR /app

COPY pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline

COPY src ./src
COPY --from=frontend-build /app/src/main/resources/static ./src/main/resources/static
RUN mvn -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

ENV PORT=8080
ENV APP_DATA_DIR=/app/data

COPY --from=backend-build /app/target/finance-backend-1.0.0.jar ./app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT} -DAPP_DATA_DIR=${APP_DATA_DIR} -jar /app/app.jar"]
