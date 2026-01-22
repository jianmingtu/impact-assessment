# Stage 1: Compile the application
FROM maven:3.9.4-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the pom and wrappers
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw mvnw
COPY src ./src

# Build the jar
RUN mvn -B -DskipTests package

# Stage 2: Create the runtime image
FROM eclipse-temurin:17-jre
WORKDIR /app

# Copy the jar from the 'build' stage
# Using a specific name check to avoid the "Unable to access jarfile" error
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]