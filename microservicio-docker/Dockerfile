# Usa Maven y Java 17 en Alpine para compilar el proyecto en una etapa independiente.
FROM maven:3.9.14-eclipse-temurin-17-alpine AS builder

# Define el directorio de trabajo para la compilación.
WORKDIR /workspace

# Copia primero el POM para conservar en caché la resolución de dependencias.
COPY pom.xml .

# Descarga las dependencias antes de copiar el código fuente.
RUN mvn -B -DskipTests dependency:go-offline

# Copia el código fuente y las pruebas después del POM.
COPY src ./src

# Compila el proyecto, ejecuta las pruebas y genera el JAR ejecutable.
RUN mvn -B clean package

# Usa únicamente un JRE Java 17 ligero para ejecutar el artefacto compilado.
FROM eclipse-temurin:17-jre-alpine AS runtime

# Define el directorio de trabajo de la aplicación.
WORKDIR /app

# Copia desde la etapa de construcción únicamente el JAR de Spring Boot.
COPY --from=builder /workspace/target/microservicio-docker-1.0.0-SNAPSHOT.jar /app/app.jar

# Configura el puerto predeterminado que Spring Boot lee desde su configuración.
ENV SERVER_PORT=8080

# Documenta el puerto HTTP que escucha dentro del contenedor.
EXPOSE 8080

# Inicia la aplicación; application.properties la enlaza a 0.0.0.0.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
