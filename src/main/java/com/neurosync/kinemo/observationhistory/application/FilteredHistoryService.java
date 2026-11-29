package com.neurosync.kinemo.observationhistory.application;
import com.neurosync.kinemo.observationhistory.domain.model.*;
import com.neurosync.kinemo.observationhistory.infrastructure.persistence.EpisodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Service @Transactional(readOnly=true)
public class FilteredHistoryService {
    private final EpisodeRepository episodes; private final HistoryService history; private final HistoryAccess access;
    public FilteredHistoryService(EpisodeRepository episodes, HistoryService history, ObjectProvider<HistoryAccess> access) {
        this.episodes=episodes;this.history=history;this.access=access.getIfAvailable(()->(a,c)->Optional.empty());
    }
    public List<EpisodeDetails> list(String actor,String child,HistoryFilter filter,int page,int size) {
        history.list(actor,child,0,1);
        return episodes.findAll(spec(child,filter),PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"occurredAt","id")))
            .stream().map(EpisodeDetails::from).toList();
    }
    public List<EpisodeDetails> report(String actor,String child,HistoryFilter filter) {
        history.list(actor,child,0,1);
        if (access.roleFor(actor,child).orElse(null)!=HistoryAccess.Role.PSYCHOLOGIST)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Solo el psicólogo asignado puede exportar el historial.");
        var rows=list(actor,child,filter,0,1001);
        if(rows.size()>1000)throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Selecciona un periodo más corto: máximo 1000 registros por reporte.");
        return rows;
    }
    private Specification<Episode> spec(String child,HistoryFilter f) {
        return (root,query,cb)-> {
            var p=new ArrayList<jakarta.persistence.criteria.Predicate>();p.add(cb.equal(root.get("childId"),child));
            if(f.from()!=null)p.add(cb.greaterThanOrEqualTo(root.get("occurredAt"),f.from()));
            if(f.to()!=null)p.add(cb.lessThanOrEqualTo(root.get("occurredAt"),f.to()));
            if(f.type().equals("crisis"))p.add(cb.isNotNull(root.get("crisisSeverity")));
            if(f.type().equals("observation"))p.add(cb.isNull(root.get("crisisSeverity")));
            if(f.severity()!=null)p.add(cb.equal(root.get("crisisSeverity"),CrisisSeverity.valueOf(f.severity())));
            if(f.reviewed()!=null)p.add(f.reviewed()?cb.isNotNull(root.get("reviewedAt")):cb.isNull(root.get("reviewedAt")));
            return cb.and(p.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
