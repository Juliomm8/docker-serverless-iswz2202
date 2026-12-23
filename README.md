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
- En la verificación final, `mvn -B test` informó **3 pruebas, 0 fallos, 0 errores y 0 omitidas**; Maven reportó un tiempo total de **4,637 s** para ese comando.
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

### Resultados reales y configuración

- `mvn clean package` terminó con `BUILD SUCCESS`; JUnit ejecutó **4 pruebas, 0 fallos y 0 errores** (Ana, Julio, parámetro ausente y parámetro vacío). Tiempo local medido: **10,998 segundos**.
- En la verificación final, `mvn -B test` informó **4 pruebas, 0 fallos, 0 errores y 0 omitidas**; Maven reportó un tiempo total de **3,209 s** para ese comando.
- `mvn azure-functions:run` encontró Azure Functions Core Tools **4.17.0** y Functions Runtime **4.1055.300.26527**. El endpoint `hello` se registró como `[GET] http://localhost:7071/api/hello`.
- El tiempo desde el inicio del comando Maven del runtime hasta la primera respuesta HTTP 200 fue **31,488 segundos**, medido localmente; incluye el arranque de Maven, Core Tools y el worker Java.
- La primera compilación tuvo un error de importación de `HttpMethod`; se corrigió para usar `com.microsoft.azure.functions.HttpMethod`. La siguiente compilación pasó.
- `func` no estaba en `PATH`, aunque Core Tools sí estaba instalado. Se resolvió usando su directorio solo en el `PATH` temporal del proceso. Azurite no estaba instalado y no se necesitó para este HTTP Trigger.
- Se seleccionó expresamente la **modalidad local permitida por el docente**. No se contrataron ni crearon recursos en Azure; estas mediciones no representan tiempos de ejecución en Azure.

En el cierre se repitieron seis solicitudes HTTP reales: `/hello` en Docker con `name=Ana`, `name=Julio` y sin parámetro, y `/api/hello` en Functions con los mismos tres casos. Todas respondieron HTTP 200, con tipo `application/json` y el mensaje esperado.

## Comparación arquitectónica

Ambas soluciones implementan el saludo con Java, pero tienen una ruta y un sufijo de respuesta propios del ejercicio. La tabla compara el modelo de operación; Azure Functions se probó solo en local y no se desplegó en Azure.

| Aspecto | Microservicio en Docker | Azure Functions Serverless |
| --- | --- | --- |
| Complejidad de implementación | Se define la aplicación Spring MVC y se empaqueta el servicio. También hay que describir la imagen, el runtime y la operación del contenedor. | La función se declara con anotaciones del trigger y depende de la estructura, el worker y el plugin de Functions. En este trabajo hubo que corregir el `PATH` de Core Tools y la importación de `HttpMethod`. |
| Empaquetado | Imagen OCI multietapa con un JAR y un JRE. | Paquete Java con clases, dependencias y metadatos de Azure Functions; el host administra la invocación. |
| Despliegue | La imagen se puede ejecutar en un servidor o una plataforma de contenedores; la imagen `juliomm08/hello:1.0` está publicada. | Se ejecutó localmente con Core Tools. Un despliegue real requeriría publicar la Function App y configurarla en Azure; eso no se realizó. |
| Escalabilidad | Se agregan réplicas y capacidad de cómputo mediante configuración del host u orquestador. | Los planes Consumption ajustan instancias automáticamente según eventos, sujetos a límites y cuotas del plan. |
| Costos | El ejemplo usa capacidad provisionada con costo mensual relativamente fijo mientras los dos servidores están encendidos. | Consumption cobra ejecuciones y recursos facturables; una aplicación inactiva puede reducir cómputo, pero almacenamiento, red y otros recursos se cobran aparte. |
| Control de infraestructura | Mayor control de sistema operativo, imagen, red y asignación de recursos, junto con mayor responsabilidad operativa. | Menor control sobre el host y el sistema operativo; Microsoft administra la infraestructura del plan. |
| Arranque en frío | Un contenedor que permanece activo no necesita arrancar por cada petición; sí puede tardar al iniciar o reiniciarse. | En Consumption puede haber arranque en frío cuando la aplicación parte de cero o escala desde cero. Depende del plan y de la carga. |
| Memoria y tiempo de ejecución | Se restringen según los recursos asignados al contenedor y la capacidad del servidor. | En el plan Consumption tradicional, la instancia tiene hasta 1,5 GB y un CPU; el tiempo de ejecución configurado es 5 minutos por defecto y 10 minutos como máximo. Una respuesta HTTP también tiene un límite de 230 segundos. |
| Persistencia del estado | La memoria del contenedor no es persistente; los datos deben guardarse en volúmenes o servicios externos. | Las funciones también deben diseñarse sin estado entre invocaciones y persistir datos en servicios externos. |
| Mantenimiento | El equipo mantiene el código, dependencias, imagen base, despliegues, capacidad y observabilidad del host. | El equipo mantiene el código, dependencias y configuración; Azure mantiene el host de Functions y la infraestructura administrada. |

Las cifras y el comportamiento de escalado de Functions varían con el plan, el sistema operativo y las cuotas regionales. En Consumption tradicional, la documentación actual indica un máximo de 200 instancias en Windows o 100 en Linux. La concurrencia, el límite de instancias y la capacidad real deben verificarse para una carga concreta; el máximo documentado no garantiza que esta función sostenga 5000 solicitudes por segundo. Véanse [planes y escalado de Azure Functions](https://learn.microsoft.com/en-us/azure/azure-functions/functions-scale) y [concurrencia](https://learn.microsoft.com/en-us/azure/azure-functions/functions-concurrency).

## Respuestas a las preguntas del docente

### ¿Qué fue más rápido de implementar y desplegar?

No se midió el tiempo dedicado a escribir cada solución ni se desplegó Azure Functions en la nube, por lo que no hay una medida de duración de implementación o despliegue remoto. En las mediciones locales disponibles, el empaquetado Maven de Serverless tardó **10,998 s**, frente a **46,015 s** para construir la imagen Docker. Los procedimientos no son equivalentes: la medición Docker incluyó descargas iniciales de imágenes base. Para quedar disponible a la primera respuesta HTTP 200, Docker tardó **2,038 s** y el runtime local de Functions **31,488 s**; la última cifra incluye Maven, Core Tools y el worker Java. Por tanto, Maven tardó menos en empaquetar y el contenedor local quedó listo antes en este entorno.

### ¿Qué complejidad se encontró en cada tecnología?

En Docker hubo que definir las etapas de construcción y ejecución, gestionar la imagen y mapear el puerto externo 8084 al interno 8080. En Serverless hubo que integrar Maven, el plugin y el runtime local de Azure Functions. Core Tools estaba instalado, pero `func` no se encontraba en el `PATH`; se agregó su carpeta solo al `PATH` de la sesión de PowerShell. También se corrigió la importación de `HttpMethod` a `com.microsoft.azure.functions.HttpMethod`. Son observaciones de este entorno, no resultados de rendimiento.

### ¿Qué arquitectura recomendaría para picos altos?

Para una demanda muy variable consideraría primero Serverless, porque el plan Consumption puede escalar automáticamente con el volumen de eventos y reduce la administración de servidores. La recomendación queda condicionada a pruebas de carga, límites de escalado y concurrencia, latencia de arranque, dependencias y presupuesto. Un servicio Docker también puede escalar horizontalmente, pero exige aprovisionar y operar la capacidad correspondiente. Serverless no siempre cuesta menos.

Las mediciones del proyecto son **locales** y corresponden a comandos y procedimientos distintos. No son benchmarks de producción, pruebas de carga ni mediciones de Azure en la nube.

## Estimación referencial de costos

Los cálculos siguientes aplican las tarifas y supuestos indicados para el ejercicio. La tarifa efectiva depende de región, moneda, contrato, uso compartido de la cuota gratuita y cambios del proveedor. La página oficial de Azure confirma las franquicias mensuales del plan Consumption tradicional; sus precios se deben comprobar para la región y suscripción elegidas. [Azure Functions: precios](https://learn.microsoft.com/azure/azure-functions/pricing).

### Azure Functions Consumption tradicional: 100 millones de solicitudes al mes

Supuestos: 512 MB facturables por invocación (**0,5 GB**), duración facturable de **0,1 s**, 100 millones de ejecuciones y las franquicias indicadas de 1 millón de ejecuciones y 400.000 GB-s. Se usan las tarifas de cálculo proporcionadas para este análisis: **$0,20 por millón de ejecuciones adicionales** y **$0,000016 por GB-s adicional**.

| Concepto | Cálculo | Estimación |
| --- | --- | ---: |
| GB-s totales | 100.000.000 × 0,5 GB × 0,1 s | 5.000.000 GB-s |
| GB-s facturables | 5.000.000 − 400.000 gratuitos | 4.600.000 GB-s |
| Cargo por cómputo | 4.600.000 × $0,000016 | $73,60 |
| Ejecuciones facturables | 100.000.000 − 1.000.000 gratuitas | 99.000.000 |
| Cargo por ejecuciones | 99 × $0,20 por millón | $19,80 |
| **Total mensual estimado** | $73,60 + $19,80 | **$93,40** |

Las franquicias de Consumption son por suscripción, compartidas por las Function Apps elegibles. La cuenta de almacenamiento asociada, red y otros servicios se cobran por separado cuando corresponda.

### Docker en dos servidores DigitalOcean

Supuestos: dos Droplets Basic de **2 vCPU y 4 GiB** a **$24 mensuales cada uno**, más un balanceador regional desde **$12 mensuales**.

| Concepto | Cálculo | Estimación |
| --- | --- | ---: |
| Dos servidores | 2 × $24 | $48/mes |
| Balanceador regional | 1 × $12 | $12/mes |
| **Total mensual estimado** | $48 + $12 | **$60/mes** |

La página oficial muestra el plan Basic de 2 vCPU y 4 GiB por $24 al mes y el balanceador regional desde $12 al mes. [DigitalOcean: Droplets](https://www.digitalocean.com/pricing/droplets), [DigitalOcean: balanceadores](https://www.digitalocean.com/pricing/load-balancers).

Los $60 no prueban que dos servidores puedan atender una carga determinada. No se hicieron pruebas de carga y no se incluyen, entre otros conceptos, impuestos, copias de seguridad, monitoreo, almacenamiento adicional, transferencia que exceda la asignación o trabajo de operación. Tampoco se incluyen en el cálculo Azure almacenamiento, red, telemetría ni otros recursos. Son cifras de referencia, no cotizaciones ni facturas.

## Caso de estudio: tienda en línea con un pico de 100 veces

Con una carga normal de **50 solicitudes por segundo** y un pico de **5000 solicitudes por segundo** durante dos horas, el factor de aumento es **100**. El pico representa **5000 × 2 × 3600 = 36.000.000 solicitudes**. Si durante las otras 22 horas se mantuvieran 50 solicitudes por segundo, habría además 3.960.000 solicitudes ese día; el escenario no especifica cuántos días se repite.

Serverless es una alternativa a evaluar para absorber ese patrón porque escala automáticamente y evita mantener toda la capacidad pico encendida durante las horas normales. Sus límites son relevantes: el escalado no es instantáneo, pueden aparecer arranques en frío y las cuotas máximas del plan o la concurrencia por instancia pueden dejar solicitudes en espera o elevar la latencia. En Consumption tradicional el máximo publicado es 200 instancias para Windows o 100 para Linux, y el plan tiene un límite de 10 minutos por ejecución, además del límite de respuesta HTTP de 230 segundos. Una ráfaga sostenida de 5000 solicitudes por segundo requiere validar región, plan, límites, dependencias y comportamiento bajo carga antes de aceptar ese nivel de servicio. Microsoft describe el [escalado controlado por eventos](https://learn.microsoft.com/azure/azure-functions/event-driven-scaling) y los [límites de hosting](https://learn.microsoft.com/en-us/azure/azure-functions/functions-scale).

Con Docker se puede dimensionar una plataforma para el pico y distribuir tráfico entre réplicas, pero el equipo debe mantener capacidad, balanceo, actualizaciones y observabilidad. Dos servidores de 2 vCPU y 4 GiB más un balanceador, aunque suman $60 bajo el supuesto de precio elegido, **no tienen capacidad demostrada** para este pico. El costo más bajo del modelo fijo no demuestra suficiencia; el costo de Serverless depende del volumen y duración facturables. Recomendaría probar primero Serverless para este perfil de ráfagas y conservar una alternativa de escalado con contenedores si las pruebas, latencia, límites o costos lo justifican.

## Conclusiones

El ejercicio permitió construir y verificar dos versiones Java de un endpoint HTTP con respuestas JSON: una aplicación Spring Boot empaquetada en una imagen Docker y una Azure Function con HTTP Trigger. Docker ofrece una unidad de empaquetado reproducible y control sobre el entorno; Functions reduce la administración del host y ofrece escalado por eventos dentro de los límites del plan.

En este equipo, el servicio Docker respondió antes de la primera solicitud que el runtime local de Functions. Esa observación describe el arranque local de estas ejecuciones y no anticipa latencia ni rendimiento en producción. Las pruebas automatizadas existentes registraron tres casos para Spring/MockMvc y cuatro para la función; además se verificaron peticiones HTTP reales para las implementaciones locales.

Para una carga uniforme y conocida, un despliegue de contenedores con capacidad dimensionada puede ofrecer costos previsibles y control operativo. Para picos variables, Serverless merece evaluarse por su escalado automático y facturación ligada al uso. La decisión final debe basarse en requisitos de latencia, volumen, límites, operación, persistencia y pruebas de carga; el proyecto no desplegó la función en Azure ni ejecutó pruebas de carga.

## Estado actual

La implementación Spring Boot está verificada localmente y su imagen `juliomm08/hello:1.0` está publicada en [Docker Hub](https://hub.docker.com/r/juliomm08/hello). La función Java se verificó con Core Tools en modalidad local, seleccionada por ser la permitida por el docente; no se crearon recursos en Azure. En la comprobación final, el contenedor `iswz2202-hello` seguía activo en 8084 y el runtime local atendía en 7071. Se documentaron la comparación arquitectónica, las respuestas a las preguntas del docente y estimaciones de costos basadas en supuestos. Las mediciones son locales y no hubo pruebas de carga.

## Evidencias visuales

Las capturas son archivos PNG copiados desde las imágenes originales del desarrollo. Se seleccionaron las vistas que muestran el procedimiento técnico con claridad y se omitieron vistas repetidas o con pestañas de otros temas.

1. **Contenedor Docker y respuesta del endpoint:** se observa la imagen `hello:1.0`, el contenedor `iswz2202-hello` publicado como `8084:8080` y una respuesta HTTP 200 en JSON. [Abrir evidencia](evidencias/01-contenedor-docker-y-respuesta.png).

   ![Contenedor Docker activo y respuesta HTTP 200 del endpoint](evidencias/01-contenedor-docker-y-respuesta.png)

2. **Publicación en Docker Hub:** la terminal muestra el envío de `juliomm08/hello:1.0` y el digest devuelto al completarse el push. [Abrir evidencia](evidencias/02-publicacion-docker-hub.png).

   ![Publicación de la imagen 1.0 en Docker Hub](evidencias/02-publicacion-docker-hub.png)

3. **Respuestas de ambos endpoints:** se ven peticiones HTTP locales a Docker y Azure Functions, con estado 200, tipo JSON y los mensajes correspondientes. [Abrir evidencia](evidencias/03-respuestas-http-docker-y-serverless.png).

   ![Pruebas HTTP locales de Docker y Azure Functions](evidencias/03-respuestas-http-docker-y-serverless.png)

## Declaración de uso de inteligencia artificial

ChatGPT se utilizó para planificación, análisis y revisión. Codex se utilizó como asistente para la implementación, las pruebas, la documentación y el control de versiones. El estudiante participó en las decisiones tecnológicas, la configuración del entorno, la verificación manual, la publicación de la imagen en Docker Hub y la recopilación de evidencias. Esta declaración identifica esas participaciones sin atribuir al estudiante modificaciones de código que no haya realizado.

## Referencias

Fuentes oficiales consultadas el 23 de diciembre de 2026:

- [Docker Docs: compilaciones multietapa](https://docs.docker.com/build/building/multi-stage/).
- [Docker Docs: ejecución de contenedores](https://docs.docker.com/engine/containers/run/).
- [Spring Boot 3.5: requisitos del sistema](https://docs.spring.io/spring-boot/3.5/system-requirements.html).
- [JUnit 5: guía de usuario](https://docs.junit.org/5.12.2/user-guide/).
- [Azure Functions: referencia para desarrolladores Java](https://learn.microsoft.com/en-us/azure/azure-functions/functions-reference-java).
- [Azure Functions: crear una función Java con Maven](https://learn.microsoft.com/en-us/azure/azure-functions/functions-create-first-java-maven).
- [Azure Functions: ejecución local con Core Tools](https://learn.microsoft.com/en-us/azure/azure-functions/functions-run-local).
- [Azure Functions: precios](https://learn.microsoft.com/azure/azure-functions/pricing).
- [Azure Functions: planes y escalado](https://learn.microsoft.com/en-us/azure/azure-functions/functions-scale).
- [Azure Functions: escalado controlado por eventos](https://learn.microsoft.com/azure/azure-functions/event-driven-scaling).
- [Azure Functions: concurrencia](https://learn.microsoft.com/en-us/azure/azure-functions/functions-concurrency).
- [DigitalOcean: precios de Droplets](https://www.digitalocean.com/pricing/droplets).
- [DigitalOcean: precios de balanceadores](https://www.digitalocean.com/pricing/load-balancers).
