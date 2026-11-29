# Verificación de funciones y entrega — 29 de noviembre de 2026

## Versión comprobada

- Backend: [5933f4c](https://github.com/Open-SourceHelper/Backend-Application/commit/5933f4c92c9a8b282e6860afaeed47efdfd7547a).
- Frontend: [65d39a3](https://github.com/Open-SourceHelper/Frontend-Application/commit/65d39a3127f69601e8555644d46af3ea52d56ac7).
- Los commits posteriores de evidencia solo actualizan documentos. La correspondencia con Render se registra en [el informe](https://github.com/Open-SourceHelper/Report/blob/main/evidence/current-release.md).

## Funciones completadas

Se completaron US21 (edición de nombres, apellidos y teléfono de la cuenta), US33 (evidencia visual privada por episodio), US36 (PDF del historial para el psicólogo asignado), US31 (modo visual o sonido suave del temporizador) y US35/US45 (filtros REST y de interfaz por fechas, tipo, intensidad y revisión).

- Mi perfil → guardar nombres, apellidos y teléfono. La API obtiene la identidad de la sesión; el cuerpo no puede cambiar correo, rol ni otra cuenta.
- Historial → Buscar en el historial → fechas inclusivas, tipo, intensidad y revisión. El servidor autoriza el perfil y filtra antes de paginar. Una consulta sin coincidencias devuelve una colección vacía; filtros incompatibles o fechas invertidas devuelven 400.
- Historial → Ver detalles → Evidencia visual. Familia y cuidador autorizado pueden adjuntar cinco imágenes PNG/JPEG por episodio, de hasta 2 MB y 12 megapíxeles. El servidor decodifica y recodifica a PNG, descarta metadatos y guarda los bytes en la base configurada, no en el disco efímero de Render. La familia puede retirar imágenes y el cuidador solo las propias. El psicólogo puede consultarlas.
- Historial del psicólogo → Descargar PDF con estos filtros. Solo el profesional asignado puede exportar. El PDF usa los mismos filtros REST; admite hasta 1000 episodios, muestra fechas UTC y no incluye las imágenes. Un rango mayor devuelve 422 y requiere reducir el periodo. No implica diagnóstico automático.
- Rutinas → configuración de transición → aviso visual o sonido suave. El sonido requiere activación del usuario y mantener abierta la página. Se avisa una vez por transición observada; si el navegador impide audio, permanece el aviso visual. No es una notificación del sistema con la página cerrada.

## Pruebas ejecutadas

- `mvn -B verify`: **41 pruebas, cero fallos, errores u omitidas; BUILD SUCCESS**. Java objetivo 21; ejecución local JDK 27, Docker JRE 21.
- `npm test -- --watch=false --browsers=ChromeHeadless`: **57 pruebas correctas**.
- `npm run build`: compilación de producción correcta. Continúan avisos de CSS BC03 (4.32 kB) y BC05 (7.54 kB), bajo el límite bloqueante de 8 kB.
- [Resumen estructurado por suite](evidence/test-results.json).
- **57 solicitudes HTTP reales** sobre el JAR, con H2 aislada en memoria: [registro saneado](evidence/local-http.json) y [reproductor](../scripts/verify-http.mjs). Solo localhost:18080; no escribe cuentas de prueba en PostgreSQL.
- Revisión de interfaz local: ingreso, edición y confirmación del perfil, búsqueda por tipo y detalle del episodio con área de evidencia. Revisión visual del PDF generado y pruebas de aislamiento ante respuestas tardías al cambiar de paciente.

Las pruebas de autorización comprueban acceso denegado a otra cuenta, lectura privada de archivos, restricciones de carga, eliminación por autor/familia, PDF solo para el psicólogo asignado y pérdida de acceso tras retirar al profesional. La persistencia se comprueba entre solicitudes en H2; no se presenta como prueba de reinicio ni de escritura nueva en PostgreSQL.

## Contrato y resultados HTTP

- `PUT /api/v1/users/me` → 200; entrada inválida → 400; sin sesión → 401.
- `GET /api/v1/children/{childId}/episodes?from=...&to=...&type=crisis&severity=mild&reviewed=false` → 200; filtro inválido → 400; sin vínculo → 403.
- `POST .../episodes/{episodeId}/evidence` multipart → 201; imagen inválida → 400; sexta imagen → 409; tamaño excesivo → 413.
- `GET .../evidence` y `GET .../evidence/{id}/file` → 200; sin autorización → 403; inexistente → 404.
- `DELETE .../evidence/{id}` → 204; rol/autor no autorizado → 403.
- `GET .../episodes/export` → 200 `application/pdf`; sin asignación de psicólogo → 403; más de 1000 registros → 422.

Las comprobaciones también cubren registro 201, duplicado 409, credenciales incorrectas 401, perfil infantil 201, invitación 201/aceptación 204, rutina 201, temporizador 200, alerta simulada 201/duplicado 409, cierre 200, episodio 201, comentario/revisión 200 y revocación del token 204/401.

## Reproducción local

```sh
mvn -B verify
java -jar target/kinemo-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=local --server.port=18080 "--spring.datasource.url=jdbc:h2:mem:release_http;DB_CLOSE_DELAY=-1" --spring.jpa.hibernate.ddl-auto=create-drop
node scripts/verify-http.mjs
```

El reproductor utiliza cuentas ficticias desechables y guarda solo en `target` un archivo de acceso al navegador para la prueba local. No publicar ese archivo. Detener el servidor descarta la base en memoria; no apuntar el escenario a Render.

## Swagger público y límites

[Swagger](https://backend-application-csvx.onrender.com/swagger-ui/index.html), [OpenAPI](https://backend-application-csvx.onrender.com/v3/api-docs), [salud](https://backend-application-csvx.onrender.com/health). La documentación es pública; los datos requieren registro, JWT y autorización sobre el niño. Try it out usa el servidor relativo `/`.

Por decisión del equipo, quedan aplazadas US20 (recuperación de contraseña por correo) y US49 (proveedor externo de notificaciones de crisis). No hay sensores físicos ni módulo de citas. Las pruebas técnicas no sustituyen actas, estimaciones, entrevistas, evaluación heurística, retrospectiva o videos reales del equipo.

## Catálogo y coherencia del flujo de cuidado

BC04 incorpora tres guías generales de uso. La inicialización es idempotente y no crea cuentas ni pacientes. Se verificaron búsqueda por categoría, ausencia de coincidencias y rechazo sin vínculo. El recorrido HTTP también confirma que el cuidador no ve una pauta DRAFT y puede verla tras PUBLISHED. Las invitaciones requieren aceptación del cuidador; el profesional recibe autorización directa de la familia. Las instrucciones personales pertenecen a las pautas, no al catálogo general.
