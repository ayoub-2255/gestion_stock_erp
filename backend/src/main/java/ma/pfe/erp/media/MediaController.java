package ma.pfe.erp.media;

import ma.pfe.erp.catalog.PersistentErpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {
    private static final Set<String> TYPES=Set.of("image/jpeg","image/png","image/webp");
    private final JdbcTemplate jdbc; private final PersistentErpService data; private final Path root; private final long maxBytes;
    public MediaController(JdbcTemplate jdbc, PersistentErpService data,@Value("${app.media-directory:./data/media}") String directory,@Value("${app.media-max-bytes:2097152}") long maxBytes) throws Exception {this.jdbc=jdbc;this.data=data;this.root=Paths.get(directory).toAbsolutePath().normalize();this.maxBytes=maxBytes;Files.createDirectories(root);}

    @PostMapping("/{entity}/{id}")
    public Map<String,String> upload(@PathVariable String entity,@PathVariable long id,@RequestParam("file") MultipartFile file) throws Exception {
        if(file.isEmpty()||file.getSize()>maxBytes) throw new IllegalArgumentException("Image vide ou superieure a 2 Mo");
        if(!TYPES.contains(file.getContentType())) throw new IllegalArgumentException("Format accepte: JPEG, PNG ou WebP");
        var ext=switch(file.getContentType()){case "image/png"->"png";case "image/webp"->"webp";default->"jpg";};
        var filename=UUID.randomUUID()+"."+ext; var target=root.resolve(filename).normalize(); if(!target.startsWith(root)) throw new IllegalArgumentException("Nom de fichier invalide");
        var spec=target(entity,id); var previous=jdbc.query("SELECT "+spec.column()+" FROM "+spec.table()+" WHERE id=?",(rs,n)->rs.getString(1),spec.id()); if(previous.isEmpty())throw new IllegalArgumentException("Entite introuvable");
        Files.copy(file.getInputStream(),target,StandardCopyOption.REPLACE_EXISTING); jdbc.update("UPDATE "+spec.table()+" SET "+spec.column()+"=? WHERE id=?",filename,spec.id());
        if(previous.get(0)!=null&&!previous.get(0).isBlank()){var old=root.resolve(previous.get(0)).normalize();if(old.startsWith(root))Files.deleteIfExists(old);} data.audit("UPLOAD_IMAGE",entity,id);
        return Map.of("path",filename,"url","/api/v1/media/files/"+filename);
    }

    @GetMapping("/files/{filename}")
    public ResponseEntity<byte[]> read(@PathVariable String filename) throws Exception { var path=root.resolve(filename).normalize(); if(!path.startsWith(root)||!Files.isRegularFile(path)) return ResponseEntity.notFound().build(); var type=Files.probeContentType(path); return ResponseEntity.ok().contentType(MediaType.parseMediaType(type==null?"application/octet-stream":type)).cacheControl(CacheControl.maxAge(java.time.Duration.ofHours(1)).cachePrivate()).body(Files.readAllBytes(path)); }

    private Target target(String entity,long id) {
        return switch(entity){case "client"->new Target("clients","logo_path",id);case "supplier"->new Target("suppliers","logo_path",id);case "profile"->{var email=SecurityContextHolder.getContext().getAuthentication().getName();var uid=jdbc.queryForObject("SELECT id FROM app_users WHERE lower(email)=lower(?)",Long.class,email);if(uid==null||uid!=id)throw new IllegalArgumentException("Profil non autorise");yield new Target("app_users","photo_path",id);}default->throw new IllegalArgumentException("Type media inconnu");};
    }
    private record Target(String table,String column,long id){}
}
