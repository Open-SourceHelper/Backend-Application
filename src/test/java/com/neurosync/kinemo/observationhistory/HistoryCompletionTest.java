package com.neurosync.kinemo.observationhistory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neurosync.kinemo.observationhistory.application.HistoryAccess;
import com.neurosync.kinemo.observationhistory.application.ClosedAlertLookup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import java.util.*;
import java.time.Instant;
import java.io.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@ActiveProfiles("test")
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:history_completion;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc(addFilters=false)
class HistoryCompletionTest {
    @Autowired MockMvc mvc;@Autowired ObjectMapper json;
    @MockitoBean HistoryAccess access;@MockitoBean ClosedAlertLookup alerts;
    String child(){var c=UUID.randomUUID().toString();for(var a:List.of("family","care","othercare","psy"))when(access.roleFor(a,c)).thenReturn(Optional.of(a.equals("family")?HistoryAccess.Role.FAMILY:a.equals("psy")?HistoryAccess.Role.PSYCHOLOGIST:HistoryAccess.Role.CAREGIVER));return c;}
    String root(String c){return "/api/v1/children/"+c+"/episodes";}
    String episode(String c,String severity)throws Exception {
        var body=new HashMap<String,Object>();body.put("description","Observación de evaluación: niño tranquilo");body.put("occurredAt",Instant.now().minusSeconds(120).toString());if(severity!=null)body.put("crisisSeverity",severity);
        var response=mvc.perform(post(root(c)).principal(()->"family").contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isCreated()).andReturn().getResponse();return json.readTree(response.getContentAsString()).path("id").asText();
    }
    @Test void filtersApplyBeforePagingAndPdfUsesSameAuthorizedFilter()throws Exception {
        String c=child();episode(c,null);String crisis=episode(c,"mild");
        mvc.perform(put(root(c)+"/"+crisis+"/review").principal(()->"psy")).andExpect(status().isOk());
        mvc.perform(get(root(c)).principal(()->"family").param("type","crisis").param("severity","mild").param("reviewed","true").param("size","1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(crisis));
        mvc.perform(get(root(c)).principal(()->"family").param("type","observation").param("severity","severe")).andExpect(status().isBadRequest());
        mvc.perform(get(root(c)).principal(()->"family").param("from","2026-12-01T00:00:00Z").param("to","2026-01-01T00:00:00Z")).andExpect(status().isBadRequest());
        mvc.perform(get(root(c)).principal(()->"stranger")).andExpect(status().isForbidden());
        mvc.perform(get(root(c)+"/export").principal(()->"family")).andExpect(status().isForbidden());
        mvc.perform(get(root(c)+"/export").principal(()->"stranger")).andExpect(status().isForbidden());
        var pdf=mvc.perform(get(root(c)+"/export").principal(()->"psy").param("type","crisis").param("reviewed","true"))
            .andExpect(status().isOk()).andExpect(content().contentType("application/pdf")).andReturn().getResponse().getContentAsByteArray();
        try(var document=org.apache.pdfbox.Loader.loadPDF(pdf)){
            var text=new org.apache.pdfbox.text.PDFTextStripper().getText(document);assertTrue(text.contains("Registros autorizados: 1"));assertTrue(text.contains("niño tranquilo"));
            var preview=new org.apache.pdfbox.rendering.PDFRenderer(document).renderImageWithDPI(0,100);
            ImageIO.write(preview,"png",new File("target/history-pdf-preview.png"));
        }
    }
    @Test void evidenceValidatesImagesPersistsAndEnforcesAccessAndRemovalOwnership()throws Exception {
        String c=child(),e=episode(c,null),path=root(c)+"/"+e+"/evidence";
        var bytes=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),"png",bytes);
        var file=new MockMultipartFile("file","foto.png","image/png",bytes.toByteArray());
        mvc.perform(multipart(path).file(file).principal(()->"psy")).andExpect(status().isForbidden());
        mvc.perform(multipart(path).file(new MockMultipartFile("file","fake.png","image/png","<script>bad</script>".getBytes())).principal(()->"care")).andExpect(status().isBadRequest());
        var result=mvc.perform(multipart(path).file(file).principal(()->"care")).andExpect(status().isCreated()).andReturn().getResponse();var id=json.readTree(result.getContentAsString()).path("id").asText();
        mvc.perform(get(path).principal(()->"psy")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(path+"/"+id+"/file").principal(()->"psy")).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        mvc.perform(get(path+"/"+id+"/file").principal(()->"stranger")).andExpect(status().isForbidden());
        mvc.perform(delete(path+"/"+id).principal(()->"othercare")).andExpect(status().isForbidden());
        for(int i=0;i<4;i++)mvc.perform(multipart(path).file(file).principal(()->"care")).andExpect(status().isCreated());
        mvc.perform(multipart(path).file(file).principal(()->"care")).andExpect(status().isConflict());
        mvc.perform(delete(path+"/"+id).principal(()->"family")).andExpect(status().isNoContent());
        mvc.perform(get(path+"/"+id+"/file").principal(()->"family")).andExpect(status().isNotFound());
    }
}
