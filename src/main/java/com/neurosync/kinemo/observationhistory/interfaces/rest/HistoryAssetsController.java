package com.neurosync.kinemo.observationhistory.interfaces.rest;
import com.neurosync.kinemo.observationhistory.application.*;
import com.neurosync.kinemo.observationhistory.infrastructure.HistoryPdfRenderer;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import java.io.IOException;
@io.swagger.v3.oas.annotations.tags.Tag(name="Historial de episodios",description="BC05: historial autorizado, evidencia visual y reportes del psicólogo asignado")
@RestController @RequestMapping("/api/v1/children/{childId}/episodes")
public class HistoryAssetsController {
    private final EpisodeEvidenceService evidence;private final FilteredHistoryService history;private final HistoryPdfRenderer pdf;
    public HistoryAssetsController(EpisodeEvidenceService evidence,FilteredHistoryService history,HistoryPdfRenderer pdf){this.evidence=evidence;this.history=history;this.pdf=pdf;}
    private String actor(Principal principal){return principal==null?null:principal.getName();}
    @GetMapping("/{episodeId}/evidence")
    public List<EpisodeEvidenceService.Metadata> list(Principal p,@PathVariable String childId,@PathVariable UUID episodeId){return evidence.list(actor(p),childId,episodeId);}
    @PostMapping(value="/{episodeId}/evidence",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @io.swagger.v3.oas.annotations.Operation(summary="Adjuntar una imagen PNG o JPEG al episodio",description="Familia o cuidador autorizado. Máximo cinco imágenes por episodio, 2 MB y 12 megapíxeles por imagen. Se valida y recodifica a PNG.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="201",description="Imagen guardada")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="400",description="Imagen inválida")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="403",description="Sin autorización o rol de psicólogo")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="409",description="El episodio ya tiene cinco imágenes")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="413",description="Imagen demasiado grande")
    public ResponseEntity<EpisodeEvidenceService.Metadata> add(Principal p,@PathVariable String childId,@PathVariable UUID episodeId,@RequestParam MultipartFile file)throws IOException {
        var result=evidence.add(actor(p),childId,episodeId,file.getBytes());return ResponseEntity.status(201).body(result);
    }
    @GetMapping("/{episodeId}/evidence/{id}/file")
    public ResponseEntity<byte[]> file(Principal p,@PathVariable String childId,@PathVariable UUID episodeId,@PathVariable UUID id){return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore()).header("X-Content-Type-Options","nosniff").body(evidence.file(actor(p),childId,episodeId,id));}
    @DeleteMapping("/{episodeId}/evidence/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Principal p,@PathVariable String childId,@PathVariable UUID episodeId,@PathVariable UUID id){evidence.remove(actor(p),childId,episodeId,id);}
    @GetMapping("/export")
    @io.swagger.v3.oas.annotations.Operation(summary="Descargar el historial filtrado en PDF",description="Solo el psicólogo asignado. Aplica los mismos filtros de la consulta del historial. Máximo 1000 episodios; las fechas del documento se muestran en UTC.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="200",description="Reporte PDF",content=@io.swagger.v3.oas.annotations.media.Content(mediaType="application/pdf",schema=@io.swagger.v3.oas.annotations.media.Schema(type="string",format="binary")))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="403",description="Sin asignación profesional vigente")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode="422",description="Reduce el periodo: más de 1000 episodios")
    public ResponseEntity<byte[]> report(Principal p,@PathVariable String childId,@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to,@RequestParam(defaultValue="all") String type,@RequestParam(required=false) String severity,@RequestParam(required=false) Boolean reviewed)throws IOException {
        var filter=new HistoryFilter(from,to,type,severity,reviewed);var rows=history.report(actor(p),childId,filter);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore()).header("Content-Disposition","attachment; filename=historial-kinemo.pdf").body(pdf.render(childId,filter,rows));
    }
}
