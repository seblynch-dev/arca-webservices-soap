package ar.gob.afip.wsaa;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Cachea en disco el loginTicketResponse (TA) devuelto por WSAA.
 *
 * <p>WSAA entrega un Ticket de Acceso valido por varias horas (tipicamente 12) y
 * rechaza nuevas solicitudes mientras el anterior siga vigente con el fault
 * "El CEE ya posee un TA valido para el acceso al WSN solicitado". Persistir el TA
 * y reutilizarlo hasta que este por expirar evita ese error.</p>
 */
public class TokenCache {

    private final Path cacheDir;

    public TokenCache(String cacheDir) {
        String dir = (cacheDir == null || cacheDir.trim().isEmpty()) ? "ta-cache" : cacheDir.trim();
        this.cacheDir = Paths.get(dir);
    }

    /**
     * Devuelve el loginTicketResponse cacheado para el servicio, o {@code null} si no existe.
     */
    public String load(String service) {
        Path file = fileFor(service);
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Persiste el loginTicketResponse del servicio para reutilizarlo mientras el TA sea valido.
     */
    public void save(String service, String loginTicketResponseXml) throws IOException {
        Files.createDirectories(cacheDir);
        Files.write(fileFor(service), loginTicketResponseXml.getBytes(StandardCharsets.UTF_8));
    }

    public Path fileFor(String service) {
        return cacheDir.resolve("ta_" + sanitize(service) + ".xml");
    }

    private String sanitize(String service) {
        return service.replaceAll("[^a-zA-Z0-9_.-]", "_");
    }
}
