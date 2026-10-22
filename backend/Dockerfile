# Imagen del backend SI-12 (research R15).
# Etapa 1: compila con el Maven wrapper y JDK 21.
# Las pruebas NO se ejecutan aquí (-DskipTests) porque necesitan una base de datos, que no
# existe durante la construcción de la imagen; se ejecutan en el servicio backend-test.
FROM eclipse-temurin:21-jdk AS compilacion
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN sh ./mvnw -B -q dependency:go-offline
COPY src src
RUN sh ./mvnw -B -q package -DskipTests

# Etapa 2: solo el .jar sobre JRE 21, con un usuario sin privilegios.
FROM eclipse-temurin:21-jre
RUN useradd --system --create-home app
WORKDIR /app
COPY --from=compilacion /app/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
