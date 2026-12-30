FROM maven:3.10.3-eclipse-temurin-21 AS build

WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B package

FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=build /app/target/cloudphoto-service-1.0.0.jar /app/cloudphoto.jar

ENV PORT=8080
EXPOSE 8080

CMD ["java", "-XX:MaxRAMPercentage=40.0", "-jar", "cloudphoto.jar"]
