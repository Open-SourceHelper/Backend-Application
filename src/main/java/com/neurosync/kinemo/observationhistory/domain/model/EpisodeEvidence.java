package com.neurosync.kinemo.observationhistory.domain.model;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
@Entity @Table(name="history_episode_evidence",indexes=@Index(name="ix_episode_evidence",columnList="episode_id"))
public class EpisodeEvidence {
    @Id private UUID id;
    @Column(name="episode_id",nullable=false) private UUID episodeId;
    @Column(nullable=false,length=128) private String authorId;
    @Column(nullable=false) private Instant createdAt;
    @JdbcTypeCode(SqlTypes.VARBINARY) @Column(nullable=false,length=2097152) private byte[] content;
    protected EpisodeEvidence() {}
    public EpisodeEvidence(UUID episodeId,String authorId,byte[] content) {
        this.id=UUID.randomUUID();this.episodeId=episodeId;this.authorId=authorId;this.content=content.clone();createdAt=Instant.now();
    }
    public UUID getId(){return id;} public UUID getEpisodeId(){return episodeId;}
    public String getAuthorId(){return authorId;} public Instant getCreatedAt(){return createdAt;}
    public byte[] content(){return content.clone();}
}
