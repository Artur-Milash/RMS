FROM eclipse-temurin:21-jdk AS build

WORKDIR /workspace

COPY gradlew gradlew
COPY gradle gradle
COPY build.gradle build.gradle
COPY settings.gradle settings.gradle
COPY restaurant-service/build.gradle restaurant-service/build.gradle
COPY reservation-service/build.gradle reservation-service/build.gradle
COPY order-service/build.gradle order-service/build.gradle
COPY reporting-service/build.gradle reporting-service/build.gradle
COPY grpc-contract/build.gradle grpc-contract/build.gradle
COPY grpc-contract/src grpc-contract/src
COPY reservation-service/src reservation-service/src

RUN --mount=type=cache,id=rms-gradle-cache,target=/root/.gradle,sharing=locked chmod +x gradlew && ./gradlew :reservation-service:bootJar --no-daemon

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /workspace/reservation-service/build/libs/reservation-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
