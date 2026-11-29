package com.neurosync.kinemo.observationhistory.application;
import com.neurosync.kinemo.observationhistory.domain.model.*;
import com.neurosync.kinemo.observationhistory.infrastructure.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.*;
import java.io.*;
import javax.imageio.ImageIO;
@Service @Transactional
public class EpisodeEvidenceService {
    public record Metadata(UUID id,String authorId,java.time.Instant createdAt,String filename) {}
    private final EpisodeEvidenceRepository evidence;private final HistoryService history;private final HistoryAccess access;private final EntityManager em;
    public EpisodeEvidenceService(EpisodeEvidenceRepository evidence,HistoryService history,ObjectProvider<HistoryAccess> access,EntityManager em) {
        this.evidence=evidence;this.history=history;this.access=access.getIfAvailable(()->(a,c)->Optional.empty());this.em=em;
    }
    private void check(String actor,String child,UUID episode){history.get(actor,child,episode);}
    public List<Metadata> list(String actor,String child,UUID episode){check(actor,child,episode);return evidence.findByEpisodeIdOrderByCreatedAtAsc(episode).stream().map(this::metadata).toList();}
    public Metadata add(String actor,String child,UUID episode,byte[] content) {
        check(actor,child,episode);
        if(access.roleFor(actor,child).orElse(null)==HistoryAccess.Role.PSYCHOLOGIST)throw status(HttpStatus.FORBIDDEN,"Solo familia o cuidadores pueden adjuntar evidencia.");
        em.find(Episode.class,episode,LockModeType.PESSIMISTIC_WRITE);
        if(evidence.countByEpisodeId(episode)>=5)throw status(HttpStatus.CONFLICT,"Máximo cinco imágenes por episodio.");
        return metadata(evidence.saveAndFlush(new EpisodeEvidence(episode,actor,sanitize(content))));
    }
    public byte[] file(String actor,String child,UUID episode,UUID id){check(actor,child,episode);return find(episode,id).content();}
    public void remove(String actor,String child,UUID episode,UUID id) {
        check(actor,child,episode);var item=find(episode,id);var role=access.roleFor(actor,child).orElse(null);
        if(role!=HistoryAccess.Role.FAMILY && !(role==HistoryAccess.Role.CAREGIVER && item.getAuthorId().equals(actor)))throw status(HttpStatus.FORBIDDEN,"No puedes retirar esta evidencia.");
        evidence.delete(item);
    }
    private EpisodeEvidence find(UUID episode,UUID id){return evidence.findByIdAndEpisodeId(id,episode).orElseThrow(()->status(HttpStatus.NOT_FOUND,"Evidencia no encontrada."));}
    private Metadata metadata(EpisodeEvidence e){return new Metadata(e.getId(),e.getAuthorId(),e.getCreatedAt(),"evidencia-"+e.getId()+".png");}
    private byte[] sanitize(byte[] bytes) {
        if(bytes.length==0 || bytes.length>2097152)throw status(HttpStatus.PAYLOAD_TOO_LARGE,"Selecciona una imagen de hasta 2 MB.");
        try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IOException();
            var reader=readers.next();try {
                var format=reader.getFormatName();if(!format.equalsIgnoreCase("png")&&!format.equalsIgnoreCase("JPEG"))throw new IOException();
                reader.setInput(input);if((long)reader.getWidth(0)*reader.getHeight(0)>12000000)throw new IOException();
                var image=reader.read(0);var output=new ByteArrayOutputStream();ImageIO.write(image,"png",output);
                if(output.size()>2097152)throw status(HttpStatus.PAYLOAD_TOO_LARGE,"La imagen procesada supera 2 MB; reduce su tamaño.");
                return output.toByteArray();
            } finally {reader.dispose();}
        } catch(IOException|IllegalArgumentException ex){throw status(HttpStatus.BAD_REQUEST,"Solo imágenes PNG o JPEG válidas, de hasta 12 megapíxeles.");}
    }
    private ResponseStatusException status(HttpStatus status,String text){return new ResponseStatusException(status,text);}
}
