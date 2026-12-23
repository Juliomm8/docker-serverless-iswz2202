# Docker y Serverless — ISWZ2202

Proyecto académico de la materia **ISWZ2202 — Diseño y Arquitectura de Software** de la Universidad de Las Américas (UDLA).

## Objetivo

Implementar y comparar el mismo servicio REST mediante contenedores Docker y Azure Functions Serverless. El servicio Java y su versión Docker están implementados; esta fase añade una función Java HTTP Trigger que se ejecuta localmente con Azure Functions Core Tools. No se crean recursos en Azure.

## Tecnologías

- Java 17
- Apache Maven
- Spring Boot 3.5.16 y Spring Web
- JUnit 5 y MockMvc
- Docker con imágenes oficiales de Maven y Eclipse Temurin
- Azure Functions Core Tools v4, Azure Functions Java Library y Maven Plugin
- Jackson para serializar la respuesta JSON de la función

## Estructura del repositorio

```text
docker-serverless-iswz2202/
├── AGENTS.md
├── README.md
├── evidencias/
│   ├── 01-contenedor-docker-y-respuesta.png
│   ├── 02-publicacion-docker-hub.png
│   └── 03-respuestas-http-docker-y-serverless.png
├── microservicio-docker/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/edu/udla/iswz2202/dockermicroservice/
│       ├── main/resources/application.properties
│       └── test/java/edu/udla/iswz2202/dockermicroservice/
└── funcion-serverless/
    ├── host.json
    ├── local.settings.example.json
    ├── pom.xml
    └── src/
        ├── main/java/edu/udla/iswz2202/serverless/
        └── test/java/edu/udla/iswz2202/serverless/
```

Los archivos generados por Maven están excluidos mediante `.gitignore`. La configuración local `funcion-serverless/local.settings.json` tampoco se publica.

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

## Azure Functions Serverless en local

### Arquitectura y HTTP Trigger

El proyecto independiente está en [`funcion-serverless`](funcion-serverless). Azure Functions Core Tools inicia el host local en el puerto 7071 y el worker Java invoca el método anotado. `@FunctionName("hello")` registra la función y `@HttpTrigger` acepta exclusivamente `GET` con autorización `ANONYMOUS` para la demostración local.

La ruta local es `/api/hello`. La función lee el parámetro `name`; si no existe o está vacío, usa `mundo`. Jackson serializa el objeto de respuesta, que devuelve HTTP 200 con `Content-Type: application/json; charset=utf-8`. Para Ana, el cuerpo HTTP verificado exactamente es:

```json
{"message":"Hola Ana desde una función"}
```

### Configuración y ejecución

Desde la raíz del repositorio, copia el ejemplo opcional de configuración local y ejecuta Maven. `local.settings.json` está excluido de Git:

```powershell
cd funcion-serverless
Copy-Item local.settings.example.json local.settings.json
$env:PATH = "$env:ProgramFiles\Microsoft\Azure Functions Core Tools;$env:PATH"
mvn clean package
mvn azure-functions:run
```

Core Tools 4.17.0 está instalado en `C:\Program Files\Microsoft\Azure Functions Core Tools`, pero no estaba en el `PATH` de la sesión. La línea de PowerShell lo añade solo al proceso actual; no cambia la configuración global. Esta función solo usa un HTTP Trigger, por lo que no necesita Azurite ni una cuenta de almacenamiento.

### Peticiones HTTP locales

Con `mvn azure-functions:run` activo:

```powershell
Invoke-WebRequest -Uri "http://localhost:7071/api/hello?name=Ana" -UseBasicParsing
Invoke-WebRequest -Uri "http://localhost:7071/api/hello?name=Julio" -UseBasicParsing
Invoke-WebRequest -Uri "http://localhost:7071/api/hello" -UseBasicParsing
```

Las respuestas reales devolvieron HTTP 200, `application/json; charset=utf-8` y los mensajes `Hola Ana desde una función`, `Hola Julio desde una función` y `Hola mundo desde una función`.

### Diferencias de implementación

| Aspecto | Servicio Docker | Azure Functions local |
| --- | --- | --- |
| Entrada | Controlador Spring MVC en `/hello` | Método Java con `@HttpTrigger` en `/api/hello` |
| Ejecución local | Contenedor Docker; host 8084 hacia el puerto interno 8080 | Functions Host y worker Java; puerto local 7071 |
| Mensaje | Termina en `desde Docker` | Termina en `desde una función` |

La tabla describe las implementaciones locales; no es la comparación definitiva de arquitecturas.

### Resultados reales y configuración

- `mvn clean package` terminó con `BUILD SUCCESS`; JUnit ejecutó **4 pruebas, 0 fallos y 0 errores** (Ana, Julio, parámetro ausente y parámetro vacío). Tiempo local medido: **10,998 segundos**.
- `mvn azure-functions:run` encontró Azure Functions Core Tools **4.17.0** y Functions Runtime **4.1055.300.26527**. El endpoint `hello` se registró como `[GET] http://localhost:7071/api/hello`.
- El tiempo desde el inicio del comando Maven del runtime hasta la primera respuesta HTTP 200 fue **31,488 segundos**, medido localmente; incluye el arranque de Maven, Core Tools y el worker Java.
- La primera compilación tuvo un error de importación de `HttpMethod`; se corrigió para usar `com.microsoft.azure.functions.HttpMethod`. La siguiente compilación pasó.
- `func` no estaba en `PATH`, aunque Core Tools sí estaba instalado. Se resolvió usando su directorio solo en el `PATH` temporal del proceso. Azurite no estaba instalado y no se necesitó para este HTTP Trigger.
- Se seleccionó expresamente la **modalidad local permitida por el docente**. No se contrataron ni crearon recursos en Azure; estas mediciones no representan tiempos de ejecución en Azure.

## Estado actual

El servicio Java está probado en Spring Boot, Docker y Azure Functions local. La imagen `juliomm08/hello:1.0` está publicada en Docker Hub; el contenedor `iswz2202-hello` permanece activo en 8084 y el runtime local de Azure Functions permanece activo en 7071 para las capturas. No se ha realizado una comparación definitiva de arquitecturas ni una estimación de costos.

## Evidencias visuales

Las capturas son archivos PNG copiados desde las imágenes originales del desarrollo. Se seleccionaron las vistas que muestran el procedimiento técnico con claridad y se omitieron vistas repetidas o con pestañas de otros temas.

1. **Contenedor Docker y respuesta del endpoint:** se observa la imagen `hello:1.0`, el contenedor `iswz2202-hello` publicado como `8084:8080` y una respuesta HTTP 200 en JSON. [Abrir evidencia](evidencias/01-contenedor-docker-y-respuesta.png).

   ![Contenedor Docker activo y respuesta HTTP 200 del endpoint](evidencias/01-contenedor-docker-y-respuesta.png)

2. **Publicación en Docker Hub:** la terminal muestra el envío de `juliomm08/hello:1.0` y el digest devuelto al completarse el push. [Abrir evidencia](evidencias/02-publicacion-docker-hub.png).

   ![Publicación de la imagen 1.0 en Docker Hub](evidencias/02-publicacion-docker-hub.png)

3. **Respuestas de ambos endpoints:** se ven peticiones HTTP locales a Docker y Azure Functions, con estado 200, tipo JSON y los mensajes correspondientes. [Abrir evidencia](evidencias/03-respuestas-http-docker-y-serverless.png).

   ![Pruebas HTTP locales de Docker y Azure Functions](evidencias/03-respuestas-http-docker-y-serverless.png)
