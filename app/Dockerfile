# Builds the app and packs it into one image. Used by deploy/compose.yaml, which builds from the repo folder.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY gradlew settings.gradle ./
COPY gradle gradle
COPY app/build.gradle app/
COPY app/src app/src
RUN sh ./gradlew --no-daemon :app:bootJar

FROM eclipse-temurin:21-jre
RUN useradd --system claimit && mkdir -p /data/photos && chown -R claimit /data
COPY --from=build /build/app/build/libs/claimit.jar /app.jar
USER claimit
ENV CLAIMIT_PHOTO_DIR=/data/photos
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app.jar"]
