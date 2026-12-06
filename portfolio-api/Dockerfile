FROM maven:3.10.2-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY portfolio-api/pom.xml portfolio-api/pom.xml
COPY portfolio-ui/pom.xml portfolio-ui/pom.xml
COPY portfolio-api/src portfolio-api/src

RUN mvn -B -ntp -pl portfolio-api -am -DskipTests package

FROM eclipse-temurin:25-jre-noble
WORKDIR /app
COPY --from=build /workspace/portfolio-api/target/portfolio-api-1.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8081
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
