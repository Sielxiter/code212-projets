ARG BASE_IMAGE=eclipse-temurin:17-jre
FROM ${BASE_IMAGE}
ARG GIT_COMMIT
ARG BUILD_NUMBER
LABEL org.opencontainers.image.revision="${GIT_COMMIT}" \
      ma.uca.code212.build="${BUILD_NUMBER}"
WORKDIR /app
COPY target/app/ /app/
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/code212-projets.jar"]
