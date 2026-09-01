FROM eclipse-temurin:21-jre

WORKDIR /app
COPY target/ikal-ops-backend-*.jar app.jar

EXPOSE 8080
USER 10001:10001
ENTRYPOINT ["java", "-jar", "app.jar"]
