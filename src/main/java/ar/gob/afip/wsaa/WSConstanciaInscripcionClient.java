package ar.gob.afip.wsaa;

import org.w3c.dom.Node;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.Name;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPBodyElement;
import jakarta.xml.soap.SOAPConnection;
import jakarta.xml.soap.SOAPConnectionFactory;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import jakarta.xml.soap.SOAPPart;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.util.Iterator;

/**
 * Cliente SOAP minimo para WS_SR_constancia_inscripcion.
 *
 * Implementa la operacion getPersona usando Token/Sign obtenidos desde WSAA.
 */
public class WSConstanciaInscripcionClient {

    private static final String SERVICE_NAMESPACE = "http://a5.soap.ws.server.puc.sr/";
    private static final String SERVICE_PREFIX = "a5";

    public String getPersona(
            String endpoint,
            AuthCredentials credentials,
            String cuitRepresentada,
            String idPersona) throws Exception {

        SOAPMessage request = buildGetPersonaRequest(credentials, cuitRepresentada, idPersona);

        SOAPConnectionFactory connectionFactory = SOAPConnectionFactory.newInstance();
        SOAPConnection connection = connectionFactory.createConnection();
        try {
            SOAPMessage response = connection.call(request, endpoint);
            return extractReturnNodeAsXml(response);
        } finally {
            connection.close();
        }
    }

    private SOAPMessage buildGetPersonaRequest(
            AuthCredentials credentials,
            String cuitRepresentada,
            String idPersona) throws SOAPException {

        MessageFactory messageFactory = MessageFactory.newInstance(SOAPConstants.SOAP_1_1_PROTOCOL);
        SOAPMessage message = messageFactory.createMessage();

        SOAPPart soapPart = message.getSOAPPart();
        SOAPEnvelope envelope = soapPart.getEnvelope();
        envelope.addNamespaceDeclaration(SERVICE_PREFIX, SERVICE_NAMESPACE);

        SOAPBody body = envelope.getBody();
        Name operationName = envelope.createName("getPersona", SERVICE_PREFIX, SERVICE_NAMESPACE);
        SOAPBodyElement operation = body.addBodyElement(operationName);

        operation.addChildElement("token").addTextNode(credentials.getToken());
        operation.addChildElement("sign").addTextNode(credentials.getSign());
        operation.addChildElement("cuitRepresentada").addTextNode(cuitRepresentada);
        operation.addChildElement("idPersona").addTextNode(idPersona);

        message.saveChanges();
        return message;
    }

    private String extractReturnNodeAsXml(SOAPMessage response) throws Exception {
        SOAPBody body = response.getSOAPBody();
        if (body == null) {
            throw new IllegalStateException("La respuesta SOAP de constancia no tiene body");
        }

        if (body.hasFault()) {
            throw new IllegalStateException("Fault SOAP constancia: " + body.getFault().getFaultString());
        }

        Iterator<?> bodyChildren = body.getChildElements();
        while (bodyChildren.hasNext()) {
            Object node = bodyChildren.next();
            if (node instanceof SOAPBodyElement) {
                SOAPBodyElement responseElement = (SOAPBodyElement) node;
                Iterator<?> responseChildren = responseElement.getChildElements();
                while (responseChildren.hasNext()) {
                    Object child = responseChildren.next();
                    if (child instanceof SOAPElement) {
                        SOAPElement element = (SOAPElement) child;
                        if ("return".equals(element.getLocalName())) {
                            return nodeToXmlString(element);
                        }
                    }
                }

                // Si no encontramos nodo return, devolvemos todo el bodyElement.
                return nodeToXmlString(responseElement);
            }
        }

        throw new IllegalStateException("No se encontraron nodos utiles en la respuesta SOAP de constancia");
    }

    private String nodeToXmlString(Node node) throws Exception {
        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        Transformer transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");

        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(node), new StreamResult(writer));
        return writer.toString();
    }
}