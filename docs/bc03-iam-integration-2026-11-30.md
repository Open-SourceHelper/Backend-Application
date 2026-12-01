# BC03 integrado con los avances del equipo

La rama feature/bc03-crisis-alert-management se actualizó desde develop el 30 de noviembre de 2026. Las bases verificadas son frontend 2ef216173475fcba60ea33f2c65747ece6ed2e98 y backend 5ad1ec2f7181d83109bf85527862e38e0c95a3c0. No se modificaron develop, master ni main.

## Compatibilidad con la aplicación actual

BC01 registra cuentas y entrega JWT. La familia crea perfiles en BC02, invita al cuidador y autoriza al psicólogo mediante Mis vinculaciones. BC03 usa la misma sesión autenticada y los perfiles de GET /api/v1/children/accessible; no necesita cuentas de demostración ni /backend-local.

Las alertas se registran con el identificador del niño autorizado y el actor del token. Las identidades técnicas no se introducen manualmente en el formulario IAM. La pantalla muestra nombres y estado de selección, e impide cambiar de niño mientras se está generando una señal o gestionando una contingencia pendiente.

La pulsera conserva su simulación de cinco segundos, el fallo de un segundo, el SOS manual y el historial persistente. El aviso profesional sigue limitado a las asignaciones vigentes. Cambiar el perfil seleccionado en la misma cuenta no reinicia la obligación de revisar una alerta. La revisión y el cierre de la crisis siguen siendo operaciones independientes.

BC04 mantiene sus rutinas, actividades, catálogo y publicación de pautas. Una alerta cerrada puede utilizarse en el registro de un episodio de BC05. Las evidencias y la exportación PDF siguen siendo privadas y están sujetas a los permisos del equipo.

## Pruebas y evidencias

- IamCrisisWorkflowTest registra cuentas reales del backend, obtiene JWT y comprueba historial, envío automático, revisión, exclusión de duplicados, aislamiento, revocación de asignaciones y cierre de sesión.
- Las pruebas Angular de BC03 comprueban cuentas sin niños, errores de perfiles, selección autorizada, cambio de paciente, nombres y conservación de la revisión obligatoria.
- El verificador HTTP del equipo cubre los cinco contextos. Se ejecutó contra una API aislada en memoria.
- El frontend incluye scripts/verify-bc03-iam.mjs. Su recorrido registra familia, cuidador y psicología; crea perfiles; acepta una invitación; vincula al profesional; comprueba las dos formas de alerta y el bloqueo profesional; y regresa a rutinas e historial. Solo acepta un origen HTTP local.

Los resultados resumidos se encuentran en docs/evidence/bc03-iam-2026-11-30.json. No se incluyen contraseñas, tokens ni cuentas personales en esta evidencia.

## Ejecución local

Usar el registro y el inicio de sesión normales del frontend. La base local de uso normal permanece en data/kinemo. Para pruebas automatizadas usar otra base temporal; no limpiar ni reemplazar la base del usuario.

En Windows, empaquetar el backend con el JAR de target detenido, o ejecutar una copia separada del JAR para que la verificación no intente reemplazar un archivo en uso.

No se incorporan sensores físicos ni un proveedor de notificaciones externas. Las pruebas no certifican Render/PostgreSQL ni la entrega fuera del navegador; el despliegue no se modificó.
