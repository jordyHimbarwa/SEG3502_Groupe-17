# Back-end CAR-HMS (Kotlin / Spring Boot) — image en deux étapes.

# 1. Compilation du JAR exécutable avec le wrapper Gradle du dépôt.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon --quiet dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon --quiet bootJar -x test

# 2. Exécution sur un JRE minimal, sous un utilisateur non privilégié.
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S carhms && adduser -S carhms -G carhms
WORKDIR /app
COPY --from=build /workspace/build/libs/*.jar app.jar
USER carhms
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
