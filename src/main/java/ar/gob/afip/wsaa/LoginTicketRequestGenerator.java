package ar.gob.afip.wsaa;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Genera el XML TRA que requiere WSAA para el metodo loginCms.
 */
public class LoginTicketRequestGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    public String generate(String service, long validityMinutes) {
        long uniqueId = Instant.now().getEpochSecond();

        Instant generationTime = Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.SECONDS);
        Instant expirationTime = Instant.now().plusSeconds(validityMinutes * 60).truncatedTo(ChronoUnit.SECONDS);

        String generationTimeText = DATE_FORMATTER.format(generationTime.atOffset(ZoneOffset.UTC));
        String expirationTimeText = DATE_FORMATTER.format(expirationTime.atOffset(ZoneOffset.UTC));

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        xml.append("<loginTicketRequest version=\"1.0\">");
        xml.append("<header>");
        xml.append("<uniqueId>").append(uniqueId).append("</uniqueId>");
        xml.append("<generationTime>").append(generationTimeText).append("</generationTime>");
        xml.append("<expirationTime>").append(expirationTimeText).append("</expirationTime>");
        xml.append("</header>");
        xml.append("<service>").append(service).append("</service>");
        xml.append("</loginTicketRequest>");

        return xml.toString();
    }
}
