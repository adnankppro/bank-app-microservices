FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY common-library/pom.xml common-library/pom.xml
COPY common-library/src common-library/src

RUN mvn -f common-library/pom.xml clean install -DskipTests

COPY gateway/pom.xml gateway/pom.xml
COPY gateway/src gateway/src

RUN mvn -f gateway/pom.xml clean package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/gateway/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]