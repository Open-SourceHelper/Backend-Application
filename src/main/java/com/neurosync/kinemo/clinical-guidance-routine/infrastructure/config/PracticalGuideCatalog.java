package com.neurosync.kinemo.clinicalguidanceroutine.infrastructure.config;

import com.neurosync.kinemo.clinicalguidanceroutine.infrastructure.persistence.PracticalGuideJpaEntity;
import com.neurosync.kinemo.clinicalguidanceroutine.infrastructure.persistence.SpringDataPracticalGuideRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

/** Shared product instructions. Individual clinical recommendations belong to ClinicalGuideline. */
@Component
@Profile({"local", "evaluation", "dev", "prod"})
public class PracticalGuideCatalog implements ApplicationRunner {
    private final SpringDataPracticalGuideRepository guides;
    public PracticalGuideCatalog(SpringDataPracticalGuideRepository guides) { this.guides = guides; }

    @Override @Transactional
    public void run(ApplicationArguments arguments) {
        for (var guide : catalog()) {
            if (!guides.existsById(guide.toDomain().id())) guides.save(guide);
        }
    }

    private List<PracticalGuideJpaEntity> catalog() {
        return List.of(
            guide("91bc0400-0000-4000-8000-000000000001", "Organizar una rutina visual", "RUTINAS",
                "1. Abre Rutinas y elige el perfil infantil autorizado.\n2. Revisa la fecha y el orden de las actividades.\n3. Consulta los apoyos visuales y las pautas publicadas por el profesional.\n4. Al realizar una actividad, márcala como completada; si no se realiza, utiliza Omitir.\n5. Configura una transición según lo acordado con la familia y mantén abierta la página para recibir el aviso."),
            guide("91bc0400-0000-4000-8000-000000000002", "Consultar las pautas compartidas", "RED DE CUIDADO",
                "1. Selecciona al niño desde Mis vinculaciones.\n2. Abre Pautas clínicas y consulta las recomendaciones publicadas para ese perfil.\n3. Los borradores solo están disponibles para su profesional autor hasta que los publique.\n4. Si necesitas aclarar una recomendación, consúltala con el profesional que la redactó. Estas guías generales explican el uso de Kinemo; las indicaciones individuales están en las pautas clínicas."),
            guide("91bc0400-0000-4000-8000-000000000003", "Registrar una observación útil", "SEGUIMIENTO",
                "1. Comprueba el perfil seleccionado y abre Historial de episodios.\n2. Pulsa Registrar lo ocurrido y elige una opción o describe lo que observaste.\n3. Revisa la fecha e indica, si lo conoces, qué pasó antes y qué ayudó.\n4. Guarda el registro. Desde Ver detalles puedes adjuntar una imagen autorizada.\n5. El psicólogo asignado podrá consultar, comentar y revisar el registro; el cuidador no necesita escribir un diagnóstico.")
        );
    }
    private PracticalGuideJpaEntity guide(String id, String title, String category, String content) {
        return new PracticalGuideJpaEntity(UUID.fromString(id), title, category, content, true);
    }
}
