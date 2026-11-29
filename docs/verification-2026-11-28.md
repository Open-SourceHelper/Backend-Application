# Verificación de integración — 28 de noviembre de 2026

Se revisaron las ramas remotas BC02, BC03 y BC05 antes de integrarlas. BC05 no tenía cambios remotos nuevos y recibió las mejoras del registro guiado en el frontend y pruebas del contrato existente en el backend.

## Resultado

- Backend BC03 en su rama: `mvn verify`, 31 pruebas correctas.
- Backend BC02: la rama antigua exigía `parentId` en el cuerpo al crear un niño. Las correcciones existentes en develop permiten utilizar el actor autenticado. Tras actualizar la rama, `ChildApiTest` y `CareContextsIntegrationTest` pasaron sus cuatro pruebas.
- Backend BC05: cinco pruebas de la API correctas, incluyendo respuestas guiadas, permisos, vínculo de alerta y revisión persistida.
- Backend integrado: `mvn verify`, 32 pruebas correctas y JAR generado.
- Frontend integrado: 39 pruebas correctas en navegador sin interfaz y compilación de producción correcta. Quedan avisos de tamaño CSS de BC03 y BC05, por debajo del límite que impide compilar.

## Recorridos de navegador contra Spring Boot

- Formulario clínico BC02: selección múltiple y opción «Otro», guardado real y comprobación de la respuesta de la API.
- BC05: registro con opciones, fallo de red y reintento sin perder respuestas, lectura desde cuidador, revisión profesional, siguiente pendiente y calendario.
- BC03 a BC05: cierre de alerta y documentación con fecha y duración estimada; intensidad confirmada por la persona.
- BC03 con dos sesiones independientes: cancelación sin crisis, alerta automática simulada, aviso prioritario en pantalla móvil, error al confirmar y reintento, desconexión y alternativa SOS manual.
- La confirmación del psicólogo se conserva al iniciar otra sesión y no cierra la alerta de familia.

Se utilizó el perfil evaluation con credenciales locales ficticias, una base H2 aislada y el origen local autorizado por CORS. No se utilizaron datos del despliegue. Esta verificación corresponde al código integrado en develop; la actualización del despliegue se realiza en el paso posterior.
