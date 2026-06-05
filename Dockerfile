FROM eclipse-temurin:21-jre

WORKDIR /app
COPY target/corporate-payments-0.0.1-SNAPSHOT.jar /app/corporate-payments.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/corporate-payments.jar"]
