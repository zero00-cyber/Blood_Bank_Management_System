
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build
COPY backend/pom.xml backend/pom.xml
COPY backend/src backend/src
RUN mvn -f backend/pom.xml clean package -DskipTests

FROM eclipse-temurin:21-jre

# Spring Boot serves the static frontend from ../frontend while running in /app/backend.
WORKDIR /app/backend
COPY --from=build /build/backend/target/*.jar /app/backend/app.jar
COPY frontend /app/frontend

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70.0", "-jar", "/app/backend/app.jar"]
