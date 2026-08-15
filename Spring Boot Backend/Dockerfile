FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app
RUN addgroup --system framehouse && adduser --system --ingroup framehouse framehouse
COPY --from=build /app/target/*.jar /app/app.jar
COPY --chown=framehouse:framehouse demo-media/ /app/uploads/
RUN mkdir -p /app/uploads/videos /app/uploads/thumbnails /app/uploads/banners /app/uploads/profile-photos \
    && chown -R framehouse:framehouse /app/uploads

USER framehouse
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70.0", "-jar", "/app/app.jar"]
