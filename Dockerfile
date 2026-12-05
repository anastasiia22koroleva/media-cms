# Стадия 1: сборка jar. Зависимости скачиваются отдельным слоем и не тянутся заново,
# если поменялся только код.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar

# Стадия 2: только JRE и jar, приложение работает не от root.
FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 --no-create-home cms
WORKDIR /app
COPY --from=build /workspace/build/libs/media-cms.jar app.jar
USER cms
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
