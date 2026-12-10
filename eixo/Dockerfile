FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon > /dev/null

COPY src src
RUN ./gradlew bootJar -x test --no-daemon \
 && find build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} app.jar \;

FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --uid 1001 eixo
COPY --from=build /app/app.jar app.jar
USER eixo

EXPOSE 8082

CMD ["sh", "-c", "exec java -jar app.jar --server.port=${PORT:-${SERVER_PORT:-8082}}"]
