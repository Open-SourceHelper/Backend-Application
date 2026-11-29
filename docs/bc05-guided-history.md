# BC05 — compatibilidad con el registro guiado

Las selecciones del frontend utilizan el contrato existente de episodios. No requieren nuevas tablas ni cambios de formato.

- `POST /api/v1/children/{childId}/episodes` guarda descripción, intensidad confirmada, duración y respuestas opcionales `trigger` y `helped`.
- `GET` del episodio conserva estas respuestas para familia, cuidador autorizado y psicólogo asignado.
- `PUT /{id}/review` conserva la primera revisión al repetirse la solicitud.
- El servidor comprueba permisos y exige una alerta cerrada del mismo niño para los registros vinculados. Impide duplicar ese vínculo.
- Descripción admite hasta 1000 caracteres. Detonante y apoyo admiten hasta 255 cada uno.

`HistoryApiTest.preservesGuidedAnswersAndReviewWhenReloadingTheEpisode` verifica el guardado y la lectura posterior de respuestas, revisión repetida y rechazo de textos que exceden el contrato. Los casos existentes comprueban permisos, alertas cerradas, duplicados y fechas futuras.

Verificado el 28 de noviembre de 2026 con cinco pruebas de la API BC05 y recorrido de navegador contra Spring Boot con las tres cuentas de evaluación en una base H2 aislada.
