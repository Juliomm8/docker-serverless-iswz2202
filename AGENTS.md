# Reglas del proyecto

- Mantener esta fase enfocada en la estructura inicial y el microservicio REST en Java 17. No implementar Docker ni Azure Functions hasta recibir instrucciones para esas fases.
- Conservar el contrato `GET /hello?name=...`: responder HTTP 200 y JSON con el mensaje `Hola <name> desde Docker`; cuando `name` falte, usar `mundo`.
- Mantener Spring Boot, Maven y el código fáciles de explicar y ejecutar localmente. El servicio debe escuchar en `0.0.0.0`, usar el puerto 8080 por defecto y permitir configurar el puerto externamente.
- Escribir nombres de clases y métodos en inglés. Escribir la documentación y los comentarios explicativos en español.
- Mantener pruebas automatizadas del contrato HTTP con JUnit y MockMvc.
- Escribir los mensajes de los commits en inglés.
- No agregar credenciales, tokens, archivos compilados ni dependencias descargadas al repositorio.
- Antes de modificar archivos, inspeccionar `git status` y preservar los cambios existentes.
