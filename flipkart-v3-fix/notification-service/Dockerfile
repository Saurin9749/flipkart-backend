FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY . .
RUN mvn -pl notification-service -am clean package -DskipTests

FROM eclipse-temurin:17-jre
RUN apt-get update && \
    apt-get install -y --no-install-recommends wget && \
    rm -rf /var/lib/apt/lists/*

RUN groupadd -r flipkart && useradd -r -g flipkart flipkart

WORKDIR /app

RUN mkdir -p /var/log/flipkart && \
    chown -R flipkart:flipkart /var/log/flipkart

COPY --from=build --chown=flipkart:flipkart /workspace/notification-service/target/*.jar app.jar

USER flipkart

EXPOSE 8085
EXPOSE 9091

HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD wget --quiet --tries=1 --spider http://localhost:9091/actuator/health || exit 1

ENTRYPOINT ["java","-XX:+UseContainerSupport","-XX:MaxRAMPercentage=75.0","-Djava.security.egd=file:/dev/./urandom","-jar","app.jar"]
