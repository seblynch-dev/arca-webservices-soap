package ar.gob.afip.wsaa;

import org.w3c.dom.Node;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.MimeHeaders;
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
 * Cliente SOAP minimo para Padron APOC (wsapoc).
 *
 * Implementa la operacion GetPublicacionAPOC usando Token/Sign obtenidos desde WSAA.
 */
public class WSApocClient {

    private static final String SERVICE_NAMESPACE = "http://tempuri.org/";
    private static final String SERVICE_PREFIX = "tem";
    private static final String SOAP_ACTION_GET_PUBLICACION_APOC = "http://tempuri.org/Service/GetPublicacionAPOC";

    public String getPublicacionAPOC(
            String endpoint,
            AuthCredentials credentials,
            String cuitDelegado,
            String cuitConsulta) throws Exception {

        SOAPMessage request = buildGetPublicacionApocRequest(credentials, cuitDelegado, cuitConsulta);

        SOAPConnectionFactory connectionFactory = SOAPConnectionFactory.newInstance();
        SOAPConnection connection = connectionFactory.createConnection();
        try {
            SOAPMessage response = connection.call(request, endpoint);
            return extractResultNodeAsXml(response, "GetPublicacionAPOCResult");
        } finally {
            connection.close();
        }
    }

    private SOAPMessage buildGetPublicacionApocRequest(
            AuthCredentials credentials,
            String cuitDelegado,
            String cuitConsulta) throws SOAPException {

        MessageFactory messageFactory = MessageFactory.newInstance(SOAPConstants.SOAP_1_1_PROTOCOL);
        SOAPMessage message = messageFactory.createMessage();

        SOAPPart soapPart = message.getSOAPPart();
        SOAPEnvelope envelope = soapPart.getEnvelope();
        envelope.addNamespaceDeclaration(SERVICE_PREFIX, SERVICE_NAMESPACE);

        SOAPBody body = envelope.getBody();
        Name operationName = envelope.createName("GetPublicacionAPOC", SERVICE_PREFIX, SERVICE_NAMESPACE);
        SOAPBodyElement operation = body.addBodyElement(operationName);

        SOAPElement credencial = operation.addChildElement("Credencial", SERVICE_PREFIX);
        credencial.addChildElement("Token", SERVICE_PREFIX).addTextNode(credentials.getToken());
        credencial.addChildElement("Sign", SERVICE_PREFIX).addTextNode(credentials.getSign());
        credencial.addChildElement("CUITDelegado", SERVICE_PREFIX).addTextNode(cuitDelegado);

        operation.addChildElement("cuit", SERVICE_PREFIX).addTextNode(cuitConsulta);

        MimeHeaders headers = message.getMimeHeaders();
        headers.setHeader("SOAPAction", '"' + SOAP_ACTION_GET_PUBLICACION_APOC + '"');

        message.saveChanges();
        return message;
    }

    private String extractResultNodeAsXml(SOAPMessage response, String resultNodeName) throws Exception {
        SOAPBody body = response.getSOAPBody();
        if (body == null) {
            throw new IllegalStateException("La respuesta SOAP de wsapoc no tiene body");
        }

        if (body.hasFault()) {
            throw new IllegalStateException("Fault SOAP wsapoc: " + body.getFault().getFaultString());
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
                        if (resultNodeName.equals(element.getLocalName())) {
                            return nodeToXmlString(element);
                        }
                    }
                }

                return nodeToXmlString(responseElement);
            }
        }

        throw new IllegalStateException("No se encontraron nodos utiles en la respuesta SOAP de wsapoc");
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
