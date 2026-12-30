# syntax=docker/dockerfile:1

FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

ENV TZ=Asia/Ho_Chi_Minh \
    JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8"

RUN groupadd --system spring && useradd --system --gid spring --no-create-home spring
COPY --from=build /workspace/target/restaurant-booking-system-0.0.1-SNAPSHOT.jar /app/app.jar
RUN chown spring:spring /app/app.jar

USER spring
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=35s --retries=6 \
    CMD curl -fsS http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
