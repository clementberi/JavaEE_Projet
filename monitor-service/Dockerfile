# À construire depuis la racine du projet : docker build -f monitor-service/Dockerfile .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Maven exige les POM de tous les modules déclarés dans le POM parent
COPY pom.xml .
COPY philosopher-service/pom.xml philosopher-service/
COPY monitor-service/pom.xml monitor-service/
COPY supervisor-service/pom.xml supervisor-service/
COPY monitor-service/src monitor-service/src
RUN mvn -B -pl monitor-service clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/monitor-service/target/monitor-service-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
