
# Stage 1: Build the Spring Boot application
FROM gradle:8.14-jdk21 AS build

WORKDIR /app

COPY . .

RUN gradle clean bootJar --no-daemon

# Copy the executable Spring Boot JAR
RUN find build/libs -maxdepth 1 -type f -name "*.jar" ! -name "*-plain.jar" -exec cp {} /app/app.jar \;

# Stage 2: Run the application
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/app.jar app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
