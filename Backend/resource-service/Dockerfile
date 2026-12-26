FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml ./
# Les identifiants locaux ne doivent pas entrer dans le JAR.
RUN --mount=type=bind,source=src/main,target=/sources \
    --mount=type=cache,id=autismcare-maven,target=/root/.m2 \
    mkdir -p src/main && cp -R /sources/. src/main/ && \
    sed -i 's|^    uri: .*|    uri: ${MONGODB_URI}|; s|^    password: .*|    password: ${RABBITMQ_PASSWORD:guest}|' src/main/resources/application.yml && \
    mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /build/target/*.jar /app/service.jar
ENV TZ=Africa/Tunis \
    EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/ \
    EUREKA_INSTANCE_PREFERIPADDRESS=true \
    SPRING_RABBITMQ_HOST=rabbitmq
# Dossier des journaux, monte sur un volume par docker compose
RUN mkdir -p /app/logs && chown 10001:10001 /app/logs
USER 10001:10001
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "/app/service.jar"]
