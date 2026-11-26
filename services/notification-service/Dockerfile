FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY services/notification-service/target/notification-service-0.1.0-SNAPSHOT.jar notification-service.jar
COPY services/notification-service/target/bridge-classes /app/classes
EXPOSE 3000
ENTRYPOINT ["java", "-cp", "/app/classes:/app/notification-service.jar", "NotificationBridgeServer"]
