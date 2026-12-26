FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src/main ./src/main
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN adduser -S devbank
COPY --from=builder /app/target/*.jar app.jar
USER devbank
# Due dates and statements follow the Brazilian day, not UTC.
ENV SPRING_PROFILES_ACTIVE=preview TZ=America/Sao_Paulo
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
