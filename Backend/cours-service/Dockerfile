FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml ./
RUN --mount=type=bind,source=src/main,target=/sources \
    --mount=type=cache,id=autismcare-maven,target=/root/.m2 \
    mkdir -p src/main && cp -R /sources/. src/main/ && \
    mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /build/target/*.jar /app/service.jar
ENV TZ=Africa/Tunis \
    SERVER_PORT=8080 \
    EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/ \
    EUREKA_INSTANCE_PREFERIPADDRESS=true
# dossier des logs, relié à un volume Docker
RUN mkdir -p /app/logs && chown 10001:10001 /app/logs
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/service.jar"]
