FROM maven:3.9-eclipse-temurin-23 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# Tệp mẫu chỉ chứa tên biến môi trường, không có giá trị bí mật
RUN cp src/main/resources/application.properties.example src/main/resources/application.properties \
    && mvn -B -q package -DskipTests

FROM eclipse-temurin:23-jre
WORKDIR /app
RUN useradd --system app
COPY --from=build /build/target/*.jar app.jar
COPY --chown=app uploads uploads
USER app
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
