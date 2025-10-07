# Stage 1: build con Maven
FROM maven:3.9.4-eclipse-temurin-17 AS build
WORKDIR /workspace

# Copiamos sólo lo necesario para aprovechar cache de capas
COPY pom.xml .
COPY mvnw mvnw
COPY .mvn .mvn
RUN mvn -v

# Copiamos el código fuente y construimos el jar (sin tests para acelerar)
COPY src ./src
RUN mvn -B -DskipTests package

# Stage 2: runtime lightweight image
FROM eclipse-temurin:17-jdk-jammy
WORKDIR /app

# Copiamos el jar generado desde la etapa de build
COPY --from=build /workspace/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
