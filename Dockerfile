# ==============================================================================
# Production Dockerfile for MyCart Java Web Application
# Runtime: Apache Tomcat 9 (JDK 17)
# Built WAR artifact: target/mycart.war
# ==============================================================================

FROM tomcat:9-jdk17
LABEL maintainer="DevOps Team <devops@mycart.local>"
LABEL app="mycart-ecommerce"
LABEL version="0.0.1-SNAPSHOT"

# Clean default webapps to optimize container size and prevent exposure of sample apps
RUN rm -rf /usr/local/tomcat/webapps/*

# Deploy compiled WAR as ROOT application
COPY target/*.war /usr/local/tomcat/webapps/ROOT.war

# JVM memory configuration tuned for laptop resource constraints
ENV JAVA_OPTS="-Xms128m -Xmx512m -XX:+UseG1GC -Djava.awt.headless=true"

# Expose standard Tomcat HTTP port
EXPOSE 8080

# Built-in container health check probing the REST API health endpoint
HEALTHCHECK --interval=15s --timeout=5s --start-period=25s --retries=3 \
  CMD curl -f http://localhost:8080/api/health || wget -q -O - http://localhost:8080/api/health || exit 1

CMD ["catalina.sh", "run"]
