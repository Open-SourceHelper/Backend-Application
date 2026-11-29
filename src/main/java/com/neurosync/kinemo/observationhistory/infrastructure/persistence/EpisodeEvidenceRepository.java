package com.neurosync.kinemo.observationhistory.infrastructure.persistence;
import com.neurosync.kinemo.observationhistory.domain.model.EpisodeEvidence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EpisodeEvidenceRepository extends JpaRepository<EpisodeEvidence,UUID> {
    List<EpisodeEvidence> findByEpisodeIdOrderByCreatedAtAsc(UUID episodeId);
    Optional<EpisodeEvidence> findByIdAndEpisodeId(UUID id,UUID episodeId);
    long countByEpisodeId(UUID episodeId);
}
