# Evidencia técnica de la entrega — 28 de noviembre de 2026

## Versiones comprobadas

- Backend: [620dc9b](https://github.com/Open-SourceHelper/Backend-Application/commit/620dc9b822ea90444d316c543841a0a39dbc14fa).
- Frontend: [9fd595d](https://github.com/Open-SourceHelper/Frontend-Application/commit/9fd595d8aa59f72a22594edd5448c1fdc867212f).
- Los commits posteriores de evidencias incorporan únicamente documentación y el reproductor HTTP; no modifican las clases de aplicación evaluadas. La correspondencia con los despliegues se registra en [el informe](https://github.com/Open-SourceHelper/Report/blob/main/evidence/current-release.md).

## Resultados ejecutados

`mvn -B clean verify`: **37 pruebas, 0 fallos, 0 errores, 0 omitidas; BUILD SUCCESS**, JAR generado. Ejecución con JDK 27 y compilación objetivo Java 21; Docker utiliza Java 21. Incluye IAM, autorización, red de cuidado, rutinas, alertas, pulsera simulada e historial. Las comprobaciones OpenAPI verifican título Kinemo API, licencia MIT, servidor relativo y documentación sin requisito de sesión para registro, inicio de sesión y salud.

`npm test -- --watch=false --browsers=ChromeHeadless`: **48 pruebas correctas**. `npm run build`: compilación de producción correcta. Persisten dos avisos CSS (4.32 kB en BC03 y 7.54 kB en BC05); no son errores y ambos están bajo el límite de 8 kB. No se afirma que no existan avisos.

El [resumen estructurado](evidence/test-results.json) relaciona los comandos, suites y resultados con los commits. No contiene variables de entorno, credenciales ni salidas privadas de las herramientas.

## Respuestas HTTP reales

Se realizaron **33 solicitudes** en una API local ejecutada desde el JAR comprobado, con H2 aislada en memoria. El [registro completo saneado](evidence/local-http.json) incluye método, ruta, estado esperado y recibido, duración y cuerpo. Las contraseñas y tokens están ocultos.

- GET /health → 200 y `{"status":"ok"}`.
- GET /v3/api-docs → 200; Swagger declara los cinco contextos y JWT.
- GET /api/v1/children sin sesión → 401.
- POST /api/v1/users → 201 para tres cuentas distintas; correo duplicado → 409; datos inválidos → 400.
- POST /api/v1/tokens → 200; contraseña incorrecta → 401.
- POST /api/v1/children → 201; cuidador sin vínculo → 403.
- Invitación → 201; aceptación y autorización profesional → 204.
- POST /api/v1/routines → 201; completar actividad → 200.
- Evento de pulsera simulada → 201; alerta abierta duplicada → 409; atención y cierre → 200.
- Episodio vinculado a alerta cerrada → 201; comentario, revisión y lectura posterior → 200, conservando la revisión.
- Retirar profesional → 204; consulta posterior de ese profesional → 403.
- Cerrar sesión → 204; usar después el mismo token → 401.

## Reproducción local

No apuntar este escenario de escritura a PostgreSQL de Render. El reproductor fija 127.0.0.1:18080 para impedir ese uso accidental.

```sh
mvn -B clean verify
java -jar target/kinemo-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=local --server.port=18080 "--spring.datasource.url=jdbc:h2:mem:release_http;DB_CLOSE_DELAY=-1" --spring.jpa.hibernate.ddl-auto=create-drop
# En otra terminal:
node scripts/verify-http.mjs
```

Al detener ese servidor se descartan la base y las cuentas ficticias de esta prueba. La prueba comprueba persistencia entre solicitudes; no representa una prueba nueva de reinicio ni una escritura en PostgreSQL. Las consultas públicas del despliegue están separadas en el informe.

## Swagger público

[Abrir Swagger](https://backend-application-csvx.onrender.com/swagger-ui/index.html), [OpenAPI](https://backend-application-csvx.onrender.com/v3/api-docs), [salud](https://backend-application-csvx.onrender.com/health).

Para leer documentación no se necesita cuenta. Para ejecutar operaciones: registrar una cuenta propia, iniciar sesión, copiar el token en Authorize → bearerAuth y trabajar solo con perfiles propios o autorizados. No publicar el token ni compartir contraseñas. El servidor relativo `/` hace que Try it out utilice la misma API que sirve Swagger.

## Alcance y límites

Cinco contextos reales BC01–BC05. Pulsera simulada y avisos internos, no sensores físicos ni proveedor SMS/correo/push. Recuperación de contraseña, edición del perfil personal, evidencia de episodios y exportación PDF siguen pendientes. Los diagramas representan también diseño objetivo y no son evidencia de ejecución de esas funciones. Las pruebas técnicas no sustituyen entrevistas, retrospectiva, estimaciones o videos del equipo.
