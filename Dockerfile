FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY --chmod=755 mvnw ./
COPY .mvn/ .mvn/
COPY pom.xml ./
COPY src/ src/
RUN sed -i 's/\r$//' mvnw && ./mvnw -B clean verify

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/*.jar /app/aetherion.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/aetherion.jar"]
