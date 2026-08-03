package ar.gob.afip.wsaa;

import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;

/**
 * Parsea loginTicketResponse y extrae Token, Sign y expirationTime.
 */
public class AuthResponseParser {

    public AuthCredentials parse(String loginTicketResponseXml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);

        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(new ByteArrayInputStream(loginTicketResponseXml.getBytes(StandardCharsets.UTF_8)));

        String token = getRequiredTagValue(doc, "token");
        String sign = getRequiredTagValue(doc, "sign");
        Instant expirationTime = parseExpirationTime(doc);

        return new AuthCredentials(token, sign, expirationTime);
    }

    private Instant parseExpirationTime(Document doc) {
        NodeList nodes = doc.getElementsByTagName("expirationTime");
        if (nodes == null || nodes.getLength() == 0) {
            return null;
        }
        String value = nodes.item(0).getTextContent();
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return OffsetDateTime.parse(value.trim()).toInstant();
    }

    private String getRequiredTagValue(Document doc, String tagName) {
        NodeList nodes = doc.getElementsByTagName(tagName);
        if (nodes == null || nodes.getLength() == 0) {
            throw new IllegalStateException("No se encontro el nodo obligatorio: " + tagName);
        }

        String value = nodes.item(0).getTextContent();
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("El nodo " + tagName + " esta vacio");
        }

        return value.trim();
    }
}
