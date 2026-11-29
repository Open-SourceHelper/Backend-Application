# Kinemo Backend

Spring Boot, Java 21, Spring Security y Spring Data JPA. Incluye IAM (BC01), perfiles y red de cuidado (BC02), alertas (BC03), orientaciones y rutinas (BC04), e historial de episodios (BC05).

## Ejecutar localmente

Requisitos: JDK 21 o superior y Maven.

    mvn spring-boot:run

El perfil predeterminado es local. La API se inicia en http://localhost:8080 y Swagger está en http://localhost:8080/swagger-ui/index.html.

La base local H2 se guarda en data/kinemo y conserva cuentas y datos entre reinicios. Esa carpeta está excluida de Git. Puede establecerse IAM_JWT_SECRET para conservar también la validez de los tokens después de reiniciar. Sin esa variable, el perfil local genera una clave efímera y será necesario volver a iniciar sesión tras reiniciar.

No se crean cuentas de usuario predeterminadas. Registre las cuentas desde el frontend o mediante POST /api/v1/users. Una cuenta nueva empieza sin pacientes.

## Registro y permisos

1. Registre una cuenta familiar, una de cuidador y una de psicología, cada una con su correo y contraseña.
2. La familia registra un perfil infantil.
3. Desde Red de cuidado, invita al correo de la cuenta de cuidador.
4. El cuidador acepta en Mis vinculaciones.
5. La familia autoriza al psicólogo por su correo desde Mis vinculaciones.
6. Los datos de BC02–BC05 quedan disponibles según el rol, la propiedad y las autorizaciones activas.

Retirar al cuidador o al psicólogo revoca el acceso a los datos del niño. Elegir el rol de psicología al registrarse no vincula pacientes automáticamente.

## IAM

La implementación adapta la estructura de learning-center-platform-master-main.zip del profesor: comandos SignUp/SignIn, servicio de comandos, agregado User, repositorio, BCrypt, servicio JWT, filtro Bearer y controladores REST.

- POST /api/v1/users: registro con email, password, role, firstName, lastName y phone opcional.
- POST /api/v1/tokens: inicio de sesión con email y password; devuelve token, expiresAt y datos públicos de la cuenta.
- GET /api/v1/users/me: cuenta autenticada.
- DELETE /api/v1/tokens/current: cierre de sesión e invalidación del token.
- GET /api/v1/children/accessible: perfiles propios o autorizados.
- GET /api/v1/care-invitations: invitaciones del cuidador autenticado.
- GET/POST /api/v1/children/{id}/professionals y DELETE /{accountId}: profesionales autorizados por la familia.

Las contraseñas se guardan con BCrypt. Los tokens duran una hora por defecto, se comprueba su firma y expiración y pueden revocarse al cerrar sesión. Los identificadores IAM comienzan en 10000 para evitar atribuir a cuentas nuevas los registros de las antiguas cuentas de evaluación.

El registro utiliza el correo como identificador y no incluye verificación del buzón, recuperación de contraseña por correo ni acreditación profesional. Las invitaciones se consultan dentro de Kinemo. La familia debe conocer la cuenta a la que autoriza.

Swagger permanece visible sin iniciar sesión. Para ejecutar operaciones protegidas, obtenga un token en POST /api/v1/tokens y péguelo en Authorize → bearerAuth.

## Render y PostgreSQL

Utilice Docker y el perfil evaluation. Configure:

- SPRING_PROFILES_ACTIVE=evaluation
- EVAL_JDBC_URL=jdbc:postgresql://HOST:5432/BASE
- EVAL_DB_USER y EVAL_DB_PASSWORD correspondientes a PostgreSQL.
- EVAL_FRONTEND_ORIGIN con el origen HTTPS exacto del frontend.
- IAM_JWT_SECRET: clave aleatoria de al menos 32 bytes, guardada únicamente en Render.
- Health Check Path: /health

Las variables EVAL_FAMILY_PASSWORD, EVAL_CAREGIVER_PASSWORD y EVAL_PSYCHOLOGIST_PASSWORD ya no se utilizan. No hay accesos HTTP Basic en el ejecutable normal. Las cuentas de evaluación permanecen únicamente como fixtures de pruebas.

El arranque agrega las tablas iam_users y iam_token_sessions y la secuencia IAM. No se eliminan tablas ni se reasignan los registros anteriores. Las asignaciones de profesionales utilizan BC04 y las invitaciones utilizan BC02.

Antes de desplegar, guarde IAM_JWT_SECRET con Save only. Después despliegue el backend, verifique /health y actualice el frontend con KINEMO_EVALUATION_API_BASE apuntando a su API.

## Verificación

    mvn verify

Las pruebas IAM comprueban registro, hashing, duplicados, roles, credenciales incorrectas, JWT alterado o expirado, revocación, aislamiento de cuentas, invitaciones y acceso entre contextos.

Las pruebas antiguas activan explícitamente legacy-demo. Sus cuentas y su controlador de sesión están en src/test y no se incluyen en el JAR de la aplicación.

## Documentación pública y versión entregada

- [Swagger UI público](https://backend-application-csvx.onrender.com/swagger-ui/index.html)
- [Contrato OpenAPI](https://backend-application-csvx.onrender.com/v3/api-docs)
- [Salud de API y base de datos](https://backend-application-csvx.onrender.com/health)
- [Evidencias, respuestas HTTP y pruebas](docs/release-verification.md)

La documentación se consulta sin cuenta. Para ejecutar operaciones con datos hay que registrarse e iniciar sesión; el token se pega en **Authorize → bearerAuth**. No existen credenciales compartidas de evaluación. Los perfiles `public-demo` y `legacy-demo` son antecedentes o fixtures; no son el modo publicado. Las funciones pendientes están declaradas en la evidencia, no se consideran terminadas por aparecer en diagramas.

## Catálogo y flujo de cuidado

BC04 instala tres guías generales de uso en los perfiles local, evaluation, dev y prod. La carga usa identificadores estables: un reinicio no duplica ni sobrescribe las guías existentes y no crea cuentas, pacientes ni asignaciones. Las consultas requieren acceso al perfil infantil. Las indicaciones individuales se guardan como pautas DRAFT y se comparten al publicar (PUBLISHED). Los cuidadores aceptan invitaciones; los psicólogos reciben una autorización directa de la familia mediante `/children/{childId}/professionals`.

## Organización de rutas por recurso

La revisión de rutas usa como referencia los controladores Users, Tokens y StudentEnrollments del ZIP Java del profesor. Cada controlador declara el recurso que atiende y las operaciones relacionadas conservan su relación padre/hijo.

- BC01. Users administra /api/v1/users y /users/me. Tokens administra /api/v1/tokens y /tokens/current.
- BC02. Children administra los perfiles y /children/{id}/clinical-profile. Care Networks agrupa /children/{id}/care-network y la bandeja /care-invitations.
- BC03. Crisis Alerts agrupa /crisis-alerts, sus notificaciones profesionales y /crisis-alerts/bracelet-events.
- BC04. Patients, Practical Guides, Clinical Guidelines y Routines tienen grupos propios. Child Professionals administra /children/{childId}/professionals.
- BC05. Episodes agrupa /children/{childId}/episodes, comentarios, revisión, evidencias y exportación.
- Health permite consultar /health sin autenticación.

Las rutas indicadas llevan /api/v1, excepto /health. La ruta anterior /api/v1/crisis-alerts/bracelet-history se mantiene como compatibilidad para clientes existentes y está oculta en OpenAPI. Los clientes nuevos deben usar /api/v1/crisis-alerts/bracelet-events, con el mismo body y el mismo parámetro childId.

Los controladores de episodios se llaman ChildEpisodesController y EpisodeAssetsController. La coordinación entre IAM, invitaciones BC02 y asignaciones BC04 pasa por CareAccountLinksService. El registro, las validaciones, los cuerpos JSON, los permisos y la revocación del token se verifican con la suite de integración.

Verificación de esta revisión, 29 de noviembre de 2026: mvn verify completó 42 pruebas con cero fallos, errores u omisiones y generó el JAR ejecutable. Se ejecutó en una copia con los mismos archivos fuente para evitar un bloqueo del directorio target de OneDrive. Las pruebas utilizan H2 y MockMvc. Cubren registro, BCrypt, duplicados, credenciales, firma y expiración JWT, cierre de sesión, aislamiento entre cuentas, invitaciones, revocación de acceso y los cinco contextos. La prueba de OpenAPI exige grupos por recurso, la ruta bracelet-events visible y las rutas legacy y del controlador de pruebas ocultas.
