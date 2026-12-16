# Build stage: JDK 25 and Maven build the jar
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /build

# the dependencies are downloaded in their own layer, so a change in the code does not download them again
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src/main src/main
RUN mvn -B -q package -DskipTests

# Runtime stage: only a JRE and the jar, run as a non-root user
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S app && adduser -S -G app app
WORKDIR /app

COPY --from=build /build/target/book-rec-service-*.jar app.jar

USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
