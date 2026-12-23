# Docker y Serverless — ISWZ2202

Proyecto académico de la materia **ISWZ2202 — Diseño y Arquitectura de Software** de la Universidad de Las Américas (UDLA).

## Objetivo

Implementar y comparar el mismo servicio REST mediante contenedores Docker y Azure Functions Serverless. En esta primera fase se prepara el repositorio y se implementa el microservicio REST en Java; Docker y Azure Functions quedan para fases posteriores.

## Tecnologías

- Java 17
- Apache Maven
- Spring Boot 3.5.16
- Spring Web
- JUnit 5 y MockMvc

## Microservicio Java

El proyecto Maven está en [`microservicio-docker`](microservicio-docker). El contrato previsto para el servicio es:

| Método y ruta | Parámetro | Respuesta |
| --- | --- | --- |
| `GET /hello` | `name` opcional, valor predeterminado `mundo` | HTTP 200 y JSON con un saludo |

Ejemplo de respuesta para `GET /hello?name=Ana`:

```json
{
  "message": "Hola Ana desde Docker"
}
```

## Compilación y ejecución

Desde el directorio del microservicio:

```powershell
cd microservicio-docker
mvn clean verify
mvn spring-boot:run
```

La aplicación está configurada para escuchar en `0.0.0.0:8080`. Para cambiar el puerto desde la línea de comandos:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8084"
```

## Peticiones HTTP

```text
GET http://localhost:8080/hello?name=Ana
GET http://localhost:8080/hello?name=Julio
GET http://localhost:8080/hello
```

La aplicación devuelve JSON. Sin `name`, usa `mundo`.

## Estado de implementación

El microservicio Java y el endpoint `GET /hello` están implementados. Las pruebas automatizadas del contrato HTTP se incorporarán en el siguiente commit de esta fase. Docker y Azure Functions todavía no están implementados.
