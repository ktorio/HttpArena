# syntax=docker/dockerfile:1
#
# Host Maven repository (requires BuildKit). Defaults to an empty stage;
# supply the host directory with a named build context:
#   docker build --build-context m2repo=$HOME/.m2/repository -t ktor-tuned .
# Use any other directory to override, e.g. --build-context m2repo=/opt/m2
# Optional JFR profiling (see ENABLE_JFR below):
#   docker build --build-arg ENABLE_JFR=true ...
#   docker run -v $PWD/jfr:/jfr ...   # recording exported to /jfr/profile.jfr on exit
# The benchmark harness (scripts/lib/framework.sh) does the mount itself when
# FRAMEWORK_BUILD_ARGS contains ENABLE_JFR=true, and moves the recording to
# results/<framework>-<profile>.jfr.
FROM scratch AS m2repo

FROM gradle:9.5.1-jdk25-corretto AS build
WORKDIR /app
# Gradle reads the mounted host repo (read-only) via maven.repo.local / mavenLocal()
# Override the Ktor catalog version with --build-arg KTOR_VERSION=x.y.z
ARG KTOR_VERSION=
ENV GRADLE_OPTS="-Dmaven.repo.local=/m2repo"
# Optional cache-redirector init script (placed in .cache-redirector/ by CI to avoid Maven Central rate limits).
# gradle.properties is listed as well so the glob never matches nothing when the directory is absent.
COPY gradle.properties .cache-redirector/* /tmp/cache-redirector/
RUN if [ -f /tmp/cache-redirector/cache-redirector.init.gradle.kts ]; then \
      mkdir -p "$GRADLE_USER_HOME/init.d" && \
      cp /tmp/cache-redirector/cache-redirector.init.gradle.kts "$GRADLE_USER_HOME/init.d/"; \
    fi; \
    rm -rf /tmp/cache-redirector
COPY build.gradle.kts settings.gradle.kts gradle.properties ./
COPY gradle/libs.versions.toml ./gradle/
RUN --mount=type=bind,from=m2repo,target=/m2repo \
    gradle ${KTOR_VERSION:+-PktorVersion=$KTOR_VERSION} dependencies --no-daemon -q 2>/dev/null || true
COPY src ./src
RUN --mount=type=bind,from=m2repo,target=/m2repo \
    gradle ${KTOR_VERSION:+-PktorVersion=$KTOR_VERSION} buildFatJar --no-daemon -q

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/build/libs/ktor-tuned-httparena.jar .
# Build-time switch: true enables JFR; the recording is dumped on exit to /jfr/profile.jfr
ARG ENABLE_JFR=false
RUN if [ "$ENABLE_JFR" = "true" ]; then \
      mkdir -p /jfr && echo "-XX:StartFlightRecording=filename=/jfr/profile.jfr,dumponexit=true,settings=profile" > /jfr.opts; \
    else : > /jfr.opts; fi
EXPOSE 8080 8081 8082 8443
ENTRYPOINT ["sh", "-c", "exec java $(cat /jfr.opts) \"$@\"", "java", \
  "-server", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxMetaspaceSize=256m", \
  "-XX:ReservedCodeCacheSize=128m", \
  "-Xss512k", \
  "-XX:+UseG1GC", \
  "-Dio.netty.transport.noNative=false", \
  "-Dio.netty.buffer.checkBounds=false", \
  "-Dio.netty.buffer.checkAccessible=false", \
  "-Dio.netty.leakDetection.level=disabled", \
  "-jar", "ktor-tuned-httparena.jar"]
