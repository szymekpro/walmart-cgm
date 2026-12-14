# Build stage
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src/ src/
RUN ./mvnw -q -B package -DskipTests && cp target/*.jar app.jar

# Runtime stage (multi-arch: works on x86 and Graviton/t4g)
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 cgm
COPY --from=build /app/app.jar app.jar
USER cgm
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=60"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
