# ---------- Stage 1: build the jar ----------
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Copy only what's needed to resolve dependencies first (cached unless pom.xml changes).
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

# Now copy the source and build. Tests run in CI, not inside the image build.
COPY src src
RUN ./mvnw -B package -DskipTests

# ---------- Stage 2: run it ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# Don't run as root inside the container.
RUN groupadd --system app && useradd --system --gid app app
USER app

COPY --from=build /workspace/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]