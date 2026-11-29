package com.neurosync.kinemo.observationhistory.infrastructure;
import com.neurosync.kinemo.observationhistory.application.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Component;
import java.io.*;
import java.util.*;
@Component
public class HistoryPdfRenderer {
    public byte[] render(String child,HistoryFilter filter,List<EpisodeDetails> rows) throws IOException {
        try(var doc=new PDDocument();var output=new ByteArrayOutputStream()) {
            var font=new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            var lines=new ArrayList<String>();lines.add("Kinemo - Historial de episodios");lines.add("Perfil infantil: "+child);
            lines.add("Desde: "+Objects.toString(filter.from(),"Sin límite")+" Hasta: "+Objects.toString(filter.to(),"Sin límite"));
            lines.add("Tipo: "+(filter.type().equals("all")?"Todos":filter.type().equals("crisis")?"Crisis":"Observación")
                +" | Intensidad: "+Objects.toString(filter.severity(),"Todas")
                +" | Revisión: "+(filter.reviewed()==null?"Todas":filter.reviewed()?"Revisado":"Pendiente"));
            lines.add("Registros autorizados: "+rows.size()+" | Fechas en UTC");lines.add("");
            for(var row:rows) {
                lines.add(row.occurredAt()+" | "+(row.crisisSeverity()==null?"Observación":row.crisisSeverity()));
                lines.add(row.description());lines.add("Duración (min): "+Objects.toString(row.durationMinutes(),"Sin registrar"));
                lines.add("Detonante: "+Objects.toString(row.trigger(),"Sin registrar"));
                lines.add("Apoyo: "+Objects.toString(row.helped(),"Sin registrar"));
                lines.add("Revisión: "+Objects.toString(row.reviewedAt(),"Pendiente"));
                row.comments().forEach(c->lines.add("Comentario: "+c.text()));lines.add("");
            }
            if(rows.isEmpty())lines.add("No hay episodios que coincidan con los filtros.");
            var wrapped=new ArrayList<String>();
            for(String raw:lines) {
                StringBuilder line=new StringBuilder();
                for(int cp:raw.replaceAll("[\\p{Cntrl}]"," ").codePoints().toArray()) {
                    String c=new String(Character.toChars(cp));try{font.encode(c);}catch(IllegalArgumentException ex){c="?";}
                    if(font.getStringWidth(line.toString()+c)/1000*11>490){wrapped.add(line.toString());line.setLength(0);}line.append(c);
                } wrapped.add(line.toString());
            }
            for(int start=0;start<wrapped.size();start+=43) {
                var page=new PDPage(PDRectangle.A4);doc.addPage(page);
                try(var stream=new PDPageContentStream(doc,page)) {
                    stream.beginText();stream.setFont(font,11);stream.setLeading(16);stream.newLineAtOffset(50,790);
                    for(int i=start;i<Math.min(start+43,wrapped.size());i++){stream.showText(wrapped.get(i));stream.newLine();}
                    stream.endText();stream.beginText();stream.setFont(font,9);stream.newLineAtOffset(50,35);stream.showText("Kinemo | Página "+doc.getNumberOfPages());stream.endText();
                }
            }doc.save(output);return output.toByteArray();
        }
    }
}
