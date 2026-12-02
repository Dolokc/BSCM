FROM node:22-alpine AS frontend-build

WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend-build

WORKDIR /app
COPY pom.xml ./
COPY backend/pom.xml backend/pom.xml
COPY backend/src backend/src
RUN rm -rf backend/src/main/resources/static/*
COPY --from=frontend-build /app/frontend/dist/ backend/src/main/resources/static/
RUN mvn -pl backend -am package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=backend-build /app/backend/target/BSCM-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
