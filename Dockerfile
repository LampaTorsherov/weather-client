# syntax=docker/dockerfile:1.7
FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS builder

WORKDIR /app

# Layers to cache gradlew
COPY gradlew ./
COPY gradle ./gradle

# Layer to cache Gradle distribution
RUN chmod +x gradlew && ./gradlew --version --no-daemon

# Copy app into builder space
COPY . .

# Run build with --no-daemon
RUN GRADLE_OPTS="--enable-native-access=ALL-UNNAMED" bash ./gradlew shadowJar --no-daemon

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS jre-builder

WORKDIR /build

COPY --from=builder /app/build/libs/weather.jar .

# Extract module list
RUN jdeps --ignore-missing-deps -q \
    --recursive \
    --multi-release 25 \
    --print-module-deps \
    weather.jar > modules.txt

# Build custom jre
RUN jlink \
    --add-modules $(cat modules.txt),jdk.crypto.ec \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=zip-6 \
    --output /jre

FROM debian:trixie-slim

# Setup env
ENV JAVA_HOME=/jre
ENV PATH="/jre/bin:${PATH}" \
    YANDEX_WEATHER_API_TIMEOUT=5000

WORKDIR /app

COPY --from=jre-builder /jre $JAVA_HOME
COPY --from=jre-builder /build/weather.jar .

EXPOSE 8080

USER 10001:10001
ENTRYPOINT ["java", "-jar", "weather.jar"]
CMD ["serve"]
