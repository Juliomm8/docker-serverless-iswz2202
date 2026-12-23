# Docker y Serverless — ISWZ2202

Proyecto académico de la materia **ISWZ2202 — Diseño y Arquitectura de Software** de la Universidad de Las Américas (UDLA).

## Objetivo

Implementar y comparar el mismo servicio REST mediante contenedores Docker y Azure Functions Serverless. El servicio Java ya está implementado y en esta fase se añade su contenerización con Docker. Azure Functions queda para una fase posterior.

## Tecnologías

- Java 17
- Apache Maven
- Spring Boot 3.5.16 y Spring Web
- JUnit 5 y MockMvc
- Docker con imágenes oficiales de Maven y Eclipse Temurin

## Microservicio REST

El proyecto Maven está en [`microservicio-docker`](microservicio-docker). El endpoint `GET /hello` recibe el parámetro opcional `name`, usa `mundo` cuando se omite y responde HTTP 200 con JSON.

Para `GET /hello?name=Ana`, el cuerpo es:

```json
{
  "message": "Hola Ana desde Docker"
}
```

### Verificación Java

Desde la raíz del repositorio:

```powershell
cd microservicio-docker
mvn clean verify
```

La verificación automatizada del servicio contiene tres pruebas MockMvc: `Ana`, `Julio` y el nombre predeterminado.

## Contenerización Docker

### Dockerfile multietapa

[`microservicio-docker/Dockerfile`](microservicio-docker/Dockerfile) usa dos etapas:

1. **builder** usa `maven:3.9.14-eclipse-temurin-17-alpine`. Copia primero `pom.xml`, resuelve las dependencias para aprovechar la caché y después copia `src`. `mvn -B clean package` compila, ejecuta las pruebas y crea el JAR.
2. **runtime** usa `eclipse-temurin:17-jre-alpine`. Copia únicamente el JAR desde la etapa anterior, configura el puerto 8080 y ejecuta Spring Boot. La configuración del servicio mantiene la escucha en `0.0.0.0`.

La disponibilidad de ambas etiquetas se verificó con:

```powershell
docker manifest inspect maven:3.9.14-eclipse-temurin-17-alpine
docker manifest inspect eclipse-temurin:17-jre-alpine
```

El archivo [`.dockerignore`](microservicio-docker/.dockerignore) excluye `target`, metadatos Git e IDE, logs y archivos `.env` del contexto de construcción.

### Construir la imagen

```powershell
cd microservicio-docker
docker build --pull --progress=plain -t hello:1.0 .
```

### Ejecutar el contenedor

```powershell
docker run -d --name iswz2202-hello -p 8084:8080 hello:1.0
```

El mapeo `8084:8080` significa **puerto 8084 del equipo → puerto 8080 del contenedor**. La aplicación escucha internamente en `0.0.0.0:8080`; las peticiones del host se realizan en `http://localhost:8084`.

### Peticiones HTTP

En Windows PowerShell se pueden comprobar las tres rutas con:

```powershell
curl.exe -i "http://localhost:8084/hello?name=Ana"
curl.exe -i "http://localhost:8084/hello?name=Julio"
curl.exe -i "http://localhost:8084/hello"
```

Las respuestas esperadas son `Hola Ana desde Docker`, `Hola Julio desde Docker` y `Hola mundo desde Docker`. Todas deben devolver HTTP 200 y `Content-Type: application/json`.

### Revisar estado, puertos y logs

```powershell
docker ps --filter "name=^/iswz2202-hello$" --format "{{.ID}} {{.Names}} {{.Status}} {{.Ports}}"
docker inspect --format "Estado={{.State.Status}} Puertos={{json .NetworkSettings.Ports}}" iswz2202-hello
docker logs --tail 40 iswz2202-hello
```

## Resultados reales de la fase Docker

- Los dos comandos `docker manifest inspect` confirmaron las etiquetas de las imágenes base.
- `docker build --pull --progress=plain -t hello:1.0 .` terminó con éxito y creó la imagen `hello:1.0`. El build ejecutó las tres pruebas: **3 aprobadas, 0 fallos y 0 errores**.
- Tiempo medido desde PowerShell para la construcción completa, incluyendo la descarga inicial de imágenes base: **46,015 segundos**.
- Tiempo medido desde `docker run` hasta la primera respuesta HTTP 200: **2,038 segundos**.
- Las peticiones reales para Ana, Julio y sin parámetros devolvieron HTTP 200, `application/json` y los mensajes esperados.
- `docker inspect` mostró el contenedor en estado `running` con el puerto `8084` del host publicado hacia el `8080` del contenedor. Los logs confirmaron que Tomcat inició en el puerto 8080.

## Publicación en Docker Hub

La imagen publicada es [`juliomm08/hello:1.0`](https://hub.docker.com/r/juliomm08/hello). La etiqueta remota `1.0` se verificó con `docker manifest inspect juliomm08/hello:1.0` y está disponible. Como la imagen ya existe en Docker Hub, no es necesario reconstruirla ni volver a publicarla para descargarla.

Para descargarla:

```powershell
docker pull juliomm08/hello:1.0
```

Para ejecutarla localmente:

```powershell
docker run -d --name iswz2202-hello-hub -p 8085:8080 juliomm08/hello:1.0
```

El ejemplo publica el puerto interno 8080 en el puerto 8085 del equipo; se verificó que 8085 estaba disponible al documentarlo. El contenedor `iswz2202-hello` que ya usa 8084 se mantiene intacto.

## Estado actual

El microservicio Java está probado y contenerizado, y la imagen `juliomm08/hello:1.0` está publicada en Docker Hub. El contenedor `iswz2202-hello` se dejó en ejecución para la captura de evidencias. Azure Functions todavía no está implementado.
