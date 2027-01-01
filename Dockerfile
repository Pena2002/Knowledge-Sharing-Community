FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -B package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/knowledge-community-1.0.0.jar app.jar
COPY docker-start.sh .
USER 10001
ENV SECURE_COOKIE=true
EXPOSE 8080
ENTRYPOINT ["sh","docker-start.sh"]
