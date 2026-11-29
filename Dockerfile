FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY . .
RUN mvn -B clean package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build --chown=10001:10001 /build/target/iron-house-gym.jar ./iron-house-gym.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=produccion
EXPOSE 8080
ENTRYPOINT ["java","-Duser.timezone=America/Lima","-jar","/app/iron-house-gym.jar"]
