# À construire depuis la racine du projet : docker build -f philosopher-service/Dockerfile .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Maven exige les POM de tous les modules déclarés dans le POM parent
COPY pom.xml .
COPY philosopher-service/pom.xml philosopher-service/
COPY monitor-service/pom.xml monitor-service/
COPY supervisor-service/pom.xml supervisor-service/
COPY philosopher-service/src philosopher-service/src
RUN mvn -B -pl philosopher-service clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/philosopher-service/target/philosopher-service-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
