# Docker y Serverless en Java 17

**Julio Mera** · ISWZ2202 · Diseño y Arquitectura de Software  
Ingeniería de Software · Universidad de Las Américas (UDLA) · Semana 13

[Prueba local](#prueba-local) · [Evidencias](#evidencias) · [Comparación](#comparación) · [Costos](#costos) · [Recomendación](#recomendación) · [Uso de IA](#uso-de-ia)

Implementé el mismo saludo de dos maneras para comparar qué cambia al ejecutar y publicar un servicio. Con Docker empaqueté mi aplicación Spring Boot en una imagen que publiqué en [Docker Hub](https://hub.docker.com/r/juliomm08/hello). Con Azure Functions escribí una función que responde a una petición HTTP y la ejecuté **en local con Core Tools**, una de las modalidades permitidas en la guía.

| Implementación | Petición GET | Respuesta que obtuve |
| --- | --- | --- |
| [Spring Boot en Docker](microservicio-docker) | `localhost:8084/hello?name=Ana` | `{"message":"Hola Ana desde Docker"}` |
| [Azure Functions](funcion-serverless) | `localhost:7071/api/hello?name=Ana` | `{"message":"Hola Ana desde una función"}` |

Probé ambos servicios con Ana, con Julio y sin enviar el parámetro `name`. En las seis peticiones recibí **HTTP 200** y una respuesta JSON. Cuando omití el nombre, ambos servicios usaron `mundo`.

[![Comprobé en PowerShell las dos respuestas HTTP 200 para Ana](evidencias/03-respuestas-http-docker-y-serverless.png)](evidencias/03-respuestas-http-docker-y-serverless.png)

## Prueba local

Trabajé en Windows 11 con PowerShell, Java 17, Maven 3.10.0, Docker Desktop y Azure Functions Core Tools 4.17.0. Para repetir la práctica desde una copia limpia, primero descargo el repositorio.

```powershell
git clone https://github.com/Juliomm8/docker-serverless-iswz2202.git
Set-Location docker-serverless-iswz2202
```

### 1. Ejecuto la imagen publicada

Con Docker Desktop activo, descargo la versión `1.0` y la inicio en el puerto 8084. Si el contenedor ya está activo, paso directamente a la petición con curl.

```powershell
docker pull juliomm08/hello:1.0
docker run -d --name iswz2202-hello -p 8084:8080 juliomm08/hello:1.0
docker logs --tail 40 iswz2202-hello
```

Una vez que Tomcat ha iniciado, compruebo la respuesta.

```powershell
curl.exe -i "http://localhost:8084/hello?name=Ana"
```

<details>
<summary><strong>Cómo probé Spring Boot, construí la imagen y la publiqué</strong></summary>

Antes de usar Docker probé el [controlador Java](microservicio-docker/src/main/java/edu/udla/iswz2202/dockermicroservice/HelloController.java) con Spring Boot 3.5.16. Desde la raíz ejecuté las pruebas y luego inicié el servicio.

```powershell
Set-Location microservicio-docker
mvn clean verify
mvn spring-boot:run
```

En otra terminal puedo consultar `curl.exe -i "http://localhost:8080/hello?name=Ana"`. Para usar otro puerto en esta prueba puedo iniciar Spring Boot con `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8084"` si está libre. Detengo Spring Boot con Ctrl+C antes de continuar.

En el [Dockerfile](microservicio-docker/Dockerfile) separé la compilación de la ejecución. Primero copié el POM y descargué las dependencias para reutilizar la caché. Después copié el código y ejecuté las pruebas con Maven. En la imagen final dejé el JRE de Java 17 y el JAR ejecutable. Excluí los archivos locales de compilación con [.dockerignore](microservicio-docker/.dockerignore).

Desde `microservicio-docker` construí y ejecuté la imagen. Este arranque es una alternativa al de la imagen descargada. Ambos usan el mismo nombre y puerto, así que solo ejecuto uno a la vez.

```powershell
docker build --pull --progress=plain -t hello:1.0 .
docker run -d --name iswz2202-hello -p 8084:8080 hello:1.0
docker ps --filter "name=iswz2202-hello"
curl.exe -i "http://localhost:8084/hello?name=Ana"
```

Para publicar la imagen usé mi cuenta de Docker Hub. Para probarla basta con descargarla.

```powershell
docker login
docker tag hello:1.0 juliomm08/hello:1.0
docker push juliomm08/hello:1.0
docker manifest inspect juliomm08/hello:1.0
```

</details>

### 2. Inicio la función en otra terminal

En [HelloFunction.java](funcion-serverless/src/main/java/edu/udla/iswz2202/serverless/HelloFunction.java) usé `@HttpTrigger` para aceptar peticiones GET sin autenticación en la demostración local. El host agrega el prefijo `/api` a la ruta. Usé Jackson para generar el JSON y UTF-8 para conservar la tilde de «función».

Desde la raíz del repositorio ejecuto estos comandos. Solo copio la configuración de ejemplo si todavía no existe una configuración local.

```powershell
Set-Location funcion-serverless
if (-not (Test-Path local.settings.json)) {
    Copy-Item local.settings.example.json local.settings.json
}
if (-not (Get-Command func -ErrorAction SilentlyContinue)) {
    $env:PATH = "$env:ProgramFiles\Microsoft\Azure Functions Core Tools;$env:PATH"
}
func --version
mvn clean package
mvn azure-functions:run
```

### 3. Compruebo los dos servicios

Dejo abierta la terminal de Functions y vuelvo a la primera. Con este bloque puedo repetir los seis casos y leer cada respuesta por separado.

```powershell
foreach ($ruta in @("http://localhost:8084/hello", "http://localhost:7071/api/hello")) {
    foreach ($consulta in @("?name=Ana", "?name=Julio", "")) {
        curl.exe -sS -i -w "\n" "$ruta$consulta"
    }
}
```

## Evidencias

| [Contenedor y respuesta HTTP](evidencias/01-contenedor-docker-y-respuesta.png) | [Publicación en Docker Hub](evidencias/02-publicacion-docker-hub.png) |
| --- | --- |
| [![Imagen local, puertos y respuesta a Ana](evidencias/01-contenedor-docker-y-respuesta.png)](evidencias/01-contenedor-docker-y-respuesta.png) | [![Envío de juliomm08/hello:1.0 y digest devuelto por Docker Hub](evidencias/02-publicacion-docker-hub.png)](evidencias/02-publicacion-docker-hub.png) |
| Verifiqué el contenedor activo, el mapeo de puertos y el JSON. | Comprobé que el envío terminó con el identificador de la imagen publicada. |

En la [captura de ambos servicios](evidencias/03-respuestas-http-docker-y-serverless.png) se distinguen los dos puertos y los mensajes recibidos. También ejecuté `mvn -B test` en cada proyecto.

| Pruebas automatizadas | Casos que comprobé | Resultado | Tiempo de Maven |
| --- | --- | ---: | ---: |
| [Spring Boot con MockMvc](microservicio-docker/src/test/java/edu/udla/iswz2202/dockermicroservice/HelloControllerTest.java) | Ana, Julio y nombre ausente | 3 de 3 | 4,637 s |
| [Azure Functions con JUnit y Mockito](funcion-serverless/src/test/java/edu/udla/iswz2202/serverless/HelloFunctionTest.java) | Los tres anteriores y nombre vacío | 4 de 4 | 3,209 s |

## Comparación

### ¿Qué fue más rápido de implementar y desplegar?

Con la imagen ya construida, **Docker estuvo listo para responder en 2,038 segundos**. En cambio, el empaquetado de la función fue el paso de preparación más corto. Para interpretar los tiempos separé lo que medí en cada etapa.

| Etapa | Docker | Azure Functions local |
| --- | --- | --- |
| Preparación | 46,015 s al construir la imagen con las descargas iniciales | 10,998 s al compilar y empaquetar con Maven |
| Desde el inicio hasta el primer HTTP 200 | 2,038 s desde `docker run` | 31,488 s desde `mvn azure-functions:run` |

El segundo comando inició Maven, Core Tools y el proceso de Java. Por eso los 31,488 segundos describen el arranque en mi equipo. No medí el tiempo total de programación ni el arranque en frío en Azure. Publiqué la imagen en Docker Hub y probé la función únicamente en local.

### ¿Qué dificultades encontré?

**Docker.** Quería evitar conflictos con otros proyectos que uso en mi equipo. Revisé los puertos y elegí el 8084 para Windows. Conservé `0.0.0.0:8080` dentro del contenedor, como pedía la guía. Con `-p 8084:8080` pude acceder al servicio sin cambiar el puerto interno.

**Azure Functions.** La primera compilación falló por la importación de `HttpMethod`. Con ayuda de Codex corregí el paquete a `com.microsoft.azure.functions.HttpMethod`. En la sesión de ejecución también faltaba la ruta de Core Tools en el `PATH`. La añadí solo a esa sesión de PowerShell.

### ¿Qué límites debo considerar?

| Criterio | Docker en servidores propios o alquilados | Azure Functions en Consumption tradicional |
| --- | --- | --- |
| Escalado y operación | Debo configurar réplicas, balanceo y capacidad. | Azure agrega instancias según la demanda y las cuotas disponibles. |
| Tiempo y memoria | Dependen del servidor, del contenedor y de la configuración de la aplicación. | Hasta 1,5 GB por instancia. El tiempo de ejecución predeterminado es de 5 minutos y el máximo es de 10. El límite de respuesta HTTP es de 230 segundos. |
| Estado | Para conservar datos al reemplazar el contenedor necesito un volumen o un servicio externo. | No puedo depender de que dos peticiones lleguen a la misma instancia. Guardaría los datos fuera de la función. |
| Arranque en frío | Una réplica activa puede responder sin reiniciarse. Crear otra requiere tiempo. | Tras un periodo de inactividad, la primera petición puede tardar más si Azure debe iniciar una instancia. |

Consulté los [límites de Azure Functions](https://learn.microsoft.com/en-us/azure/azure-functions/functions-scale) para evaluar un despliegue hipotético. En la práctica local no alcancé esos límites.

## Costos

Para **100 millones de solicitudes al mes** estimé el costo de alojar cada alternativa. Elegí los siguientes supuestos para poder repetir el cálculo. No contraté infraestructura para la práctica.

| Escenario | Cálculo mensual | Total estimado |
| --- | --- | ---: |
| Docker en DigitalOcean | Dos servidores de 2 vCPU y 4 GiB a USD 24 cada uno más un balanceador regional desde USD 12 | **USD 60,00** |
| Azure Functions Consumption tradicional | USD 73,60 de cómputo más USD 19,80 por ejecuciones | **USD 93,40** |

<details>
<summary><strong>Cómo calculé el costo de Azure Functions</strong></summary>

Supuse una ejecución por solicitud, 0,5 GB de memoria facturable, 100 ms de duración facturable y la totalidad de la cuota mensual gratuita disponible.

| Concepto | Operación | Resultado |
| --- | --- | ---: |
| Consumo total | 100.000.000 × 0,5 GB × 0,1 s | 5.000.000 GB-s |
| Consumo facturable | 5.000.000 − 400.000 | 4.600.000 GB-s |
| Cómputo | 4.600.000 × USD 0,000016 | USD 73,60 |
| Ejecuciones | (100 − 1) millones × USD 0,20 por millón | USD 19,80 |
| **Total** | **73,60 + 19,80** | **USD 93,40** |

</details>

Usé como referencia los precios de [Azure Functions](https://learn.microsoft.com/azure/azure-functions/pricing), [servidores](https://www.digitalocean.com/pricing/droplets) y [balanceadores](https://www.digitalocean.com/pricing/load-balancers). Excluí impuestos, almacenamiento adicional, tráfico excedente, monitoreo y trabajo de operación. El precio depende de la región y del consumo. No hice pruebas de carga para comprobar cuántas solicitudes admitirían los dos servidores.

## Recomendación

### ¿Qué elegiría para una tienda con picos de tráfico?

**Elegiría Serverless como primera opción para las operaciones breves y sin estado de la tienda.** Pasar de 50 a 5.000 solicitudes por segundo multiplica la demanda por 100. Durante dos horas, la tienda recibiría **5.000 × 7.200 = 36 millones de solicitudes**. Analicé este pico por separado del ejemplo mensual porque desconozco con qué frecuencia se repite.

1. **Escalado.** Azure puede agregar instancias durante el pico. Antes de una campaña probaría cuánto tarda en absorber el aumento y cuántas solicitudes simultáneas admite cada instancia.
2. **Costo.** Evitaría reservar capacidad para 5.000 solicitudes por segundo durante todo el día. Aunque los servidores del ejemplo cuestan menos, desconozco cuántos necesitaría para sostener el pico.
3. **Operación y latencia.** Reduciría el trabajo de administrar servidores. Aun así, mediría la demora de las primeras respuestas y comprobaría si la base de datos soporta las conexiones de las nuevas instancias.

Mi conclusión es que el tiempo de arranque local sirve para planificar una demostración. Para decidir cómo alojar la tienda, tendría que medir la latencia y los errores durante un pico realista, además del costo de sostenerlo.

## Uso de IA

Usé ChatGPT para organizar la práctica, revisar los cálculos y mejorar la redacción de este README. Usé Codex para implementar el código, corregir errores, ejecutar pruebas, organizar las capturas y preparar los commits.

Elegí Java porque es el lenguaje con el que tengo más experiencia. Por criterio propio cambié el puerto externo del ejemplo de la guía de 8080 a 8084 para evitar conflictos con mis otros proyectos. También ejecuté las consultas manuales, publiqué la imagen con mi cuenta `juliomm08` y tomé las capturas de los resultados.

## Referencias

<details>
<summary>Documentación y tarifas que consulté el 23 de diciembre de 2026</summary>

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

</details>
