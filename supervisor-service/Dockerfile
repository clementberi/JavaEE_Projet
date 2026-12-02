# À construire depuis la racine du projet : docker build -f supervisor-service/Dockerfile .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Maven exige les POM de tous les modules déclarés dans le POM parent
COPY pom.xml .
COPY philosopher-service/pom.xml philosopher-service/
COPY monitor-service/pom.xml monitor-service/
COPY supervisor-service/pom.xml supervisor-service/
COPY supervisor-service/src supervisor-service/src
RUN mvn -B -pl supervisor-service clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/supervisor-service/target/supervisor-service-*.jar app.jar
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "app.jar"]
