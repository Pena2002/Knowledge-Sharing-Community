FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -B package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/knowledge-community-1.0.0.jar app.jar
USER 10001
ENV SECURE_COOKIE=true
ENTRYPOINT ["java","-XX:MaxRAMPercentage=60","-jar","app.jar"]
