# Start the build stage with a Java 25 JDK so Gradle can compile the source.
FROM eclipse-temurin:25-jdk AS build

# Set the working directory for subsequent build commands and relative paths.
WORKDIR /workspace

# Copy the wrapper JAR and settings that pin the Gradle distribution.
COPY gradle/ gradle/

# Copy the wrapper launcher and give it execute permission inside the image.
COPY --chmod=755 gradlew ./

# Copy the project and dependency definitions before the application source.
COPY build.gradle.kts settings.gradle.kts ./

# Copy the application code and resources, including the Flyway migrations.
COPY src/main/ src/main/

# Package the application and its runtime dependencies as an executable JAR.
RUN ./gradlew --no-daemon bootJar

# Start a fresh runtime stage with the Java 25 runtime.
FROM eclipse-temurin:25-jre

# Set the directory that will hold the runnable application.
WORKDIR /app

# Bring only the packaged JAR over from the build stage.
COPY --from=build /workspace/build/libs/backend-engineering-lab.jar app.jar

# Run the application with an unprivileged user and group.
USER 10001:10001

# Declare the container's HTTP port. Compose controls how it is published.
EXPOSE 8080

# Launch Spring Boot when the container starts.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
