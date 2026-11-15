# syntax=docker/dockerfile:1
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN --mount=type=secret,id=github_username,env=GITHUB_USERNAME,required=true \
    --mount=type=secret,id=github_token,env=GITHUB_TOKEN,required=true \
    mvn clean verify --settings settings.xml

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build --chown=app:app /app/target/*.jar app.jar
USER app
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
