# Build
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline

COPY src src
RUN mvn -B -q -DskipTests package

# Runtime
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN groupadd --system ojt && useradd --system --gid ojt --create-home ojt
COPY --from=build /app/target/ojt-api-0.1.0-SNAPSHOT.jar app.jar
RUN mkdir -p /app/uploads && chown -R ojt:ojt /app
USER ojt

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
