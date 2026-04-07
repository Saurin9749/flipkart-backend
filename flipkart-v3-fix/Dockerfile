FROM eclipse-temurin:17-jre

# Install wget (needed for healthcheck)
RUN apt-get update && \
    apt-get install -y wget && \
    rm -rf /var/lib/apt/lists/*

# Create non-root user
RUN groupadd -r flipkart && useradd -r -g flipkart flipkart

WORKDIR /app

# Create log directory
RUN mkdir -p /var/log/flipkart && \
    chown -R flipkart:flipkart /var/log/flipkart

# Copy built JAR (ensure mvn clean package ran)
ARG JAR_FILE=target/*.jar
COPY --chown=flipkart:flipkart ${JAR_FILE} app.jar

USER flipkart

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget --quiet --tries=1 --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java","-XX:+UseContainerSupport","-XX:MaxRAMPercentage=75.0","-Djava.security.egd=file:/dev/./urandom","-Dspring.profiles.active=docker","-jar","app.jar"]
