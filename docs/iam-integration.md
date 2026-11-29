# IAM e integración de cuentas — 28 de noviembre de 2026

## Implementación

La referencia es `Materiales/learning-center-platform-master-main.zip`. Se adaptaron los comandos SignUp/SignIn, el servicio de comandos, el agregado User, el repositorio, BCrypt, el servicio JWT y el filtro Bearer a los roles de Kinemo.

Las cuentas se almacenan en `iam_users`. Las sesiones JWT se almacenan en `iam_token_sessions` para invalidarlas al cerrar sesión. La API utiliza el identificador autenticado como propietario o responsable; no acepta una identidad arbitraria enviada desde el frontend.

Las cuentas nuevas no reciben los permisos de las antiguas cuentas 7001, 7002 y 7003. Las fixtures antiguas y su controlador de sesión se movieron a `src/test`, excluido del JAR ejecutable. El perfil de evaluación dejó de utilizar contraseñas fijas.

## Integración de contextos

- BC02 obtiene los perfiles accesibles para cada cuenta. La familia crea niños, invita cuidadores y administra la red. El cuidador acepta una invitación dirigida al correo de su cuenta.
- La familia autoriza o retira una cuenta de psicología. Esa autorización actualiza las asignaciones de BC04.
- BC03 consulta las asignaciones activas para entregar sus avisos; recibe el mismo identificador autenticado que los demás contextos.
- BC04 mantiene las reglas de rutinas y pautas con las cuentas nuevas.
- BC05 consulta los perfiles autorizados con sus nombres, conserva los episodios y permite la revisión únicamente al profesional asignado.

El registro permite elegir uno de los tres roles del producto y no ofrece rol de administración. Registrarse como psicólogo no concede acceso a ningún paciente. El registro no incluye verificación del buzón, validación de colegiatura ni recuperación de contraseña por correo.

## Verificaciones realizadas

- Backend: 37 pruebas correctas y compilación del JAR en una carpeta de salida nueva.
- Frontend: 48 pruebas correctas y compilación de producción.
- Navegador con tres cuentas registradas desde la interfaz: creación de niño, invitación y aceptación, autorización profesional, episodio compartido, revisión y calendario, rutina y alerta de pulsera simulada.
- Recarga de página: la sesión se conserva y se consulta con el backend.
- Cierre de sesión: la API rechaza el token revocado. También rechaza HTTP Basic y las credenciales antiguas.
- Reinicio con base persistente: se conservan cuenta, niño, episodio y revisión. El token cerrado sigue revocado.
- Inspección del JAR: no contiene LocalIntegrationDemo, LocalIntegrationSessionController ni la configuración de cuentas HTTP Basic.

Las pruebas de persistencia utilizaron H2 en disco con datos ficticios aislados. La versión IAM ya está desplegada con PostgreSQL. Las evidencias actuales y los commits se registran en [verificación de entrega](release-verification.md). Las conexiones PostgreSQL existentes se conservan; las tablas IAM se agregan mediante la configuración JPA actual.

## Activación en Render

1. Backend-Application → Environment → Edit → Add variable.
2. Agregar `IAM_JWT_SECRET`, generar un valor aleatorio y guardar con **Save only**.
3. Mantener `SPRING_PROFILES_ACTIVE=evaluation`, las variables `EVAL_DB_*`, `EVAL_JDBC_URL` y `EVAL_FRONTEND_ORIGIN`.
4. Desplegar el backend actualizado y comprobar `/health`.
5. Desplegar el frontend con `KINEMO_EVALUATION_API_BASE` apuntando al mismo backend.
6. Registrar cuentas nuevas. Las contraseñas son elegidas por cada persona; no se publican credenciales fijas.

Las variables `EVAL_FAMILY_PASSWORD`, `EVAL_CAREGIVER_PASSWORD` y `EVAL_PSYCHOLOGIST_PASSWORD` pueden retirarse después de comprobar el nuevo despliegue, porque el ejecutable IAM no las utiliza.
