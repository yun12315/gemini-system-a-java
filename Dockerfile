# Simple container to run the app
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/gemini-system-a-java-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
