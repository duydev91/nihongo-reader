FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN chmod +x ./gradlew && ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/nihongo-reader-1.0.0.jar app.jar
ENV SERVER_ADDRESS=0.0.0.0
CMD ["sh", "-c", "exec java -XX:MaxRAMPercentage=70.0 -Dserver.address=${SERVER_ADDRESS} -Dserver.port=${PORT:-8080} -jar app.jar"]

