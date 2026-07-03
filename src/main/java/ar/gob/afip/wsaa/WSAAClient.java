package ar.gob.afip.wsaa;

import javax.xml.soap.MessageFactory;
import javax.xml.soap.MimeHeaders;
import javax.xml.soap.Name;
import javax.xml.soap.SOAPBody;
import javax.xml.soap.SOAPBodyElement;
import javax.xml.soap.SOAPConnection;
import javax.xml.soap.SOAPConnectionFactory;
import javax.xml.soap.SOAPConstants;
import javax.xml.soap.SOAPElement;
import javax.xml.soap.SOAPEnvelope;
import javax.xml.soap.SOAPException;
import javax.xml.soap.SOAPMessage;
import javax.xml.soap.SOAPPart;
import java.util.Iterator;

/**
 * Cliente SOAP para invocar WSAA.loginCms.
 */
public class WSAAClient {

    private static final String WSAA_NAMESPACE = "http://wsaa.view.sua.dvadac.desein.afip.gov";
    private static final String WSAA_PREFIX = "wsaa";

    public String loginCms(String endpoint, String cmsBase64) throws Exception {
        SOAPMessage request = buildRequest(cmsBase64);

        SOAPConnectionFactory connectionFactory = SOAPConnectionFactory.newInstance();
        SOAPConnection connection = connectionFactory.createConnection();
        try {
            SOAPMessage response = connection.call(request, endpoint);
            return extractLoginCmsReturn(response);
        } finally {
            connection.close();
        }
    }

    private SOAPMessage buildRequest(String cmsBase64) throws SOAPException {
        MessageFactory messageFactory = MessageFactory.newInstance(SOAPConstants.SOAP_1_1_PROTOCOL);
        SOAPMessage message = messageFactory.createMessage();

        SOAPPart soapPart = message.getSOAPPart();
        SOAPEnvelope envelope = soapPart.getEnvelope();
        envelope.addNamespaceDeclaration(WSAA_PREFIX, WSAA_NAMESPACE);

        SOAPBody body = envelope.getBody();
        Name operationName = envelope.createName("loginCms", WSAA_PREFIX, WSAA_NAMESPACE);
        SOAPBodyElement operation = body.addBodyElement(operationName);

        SOAPElement in0 = operation.addChildElement("in0");
        in0.addTextNode(cmsBase64);

        // WSAA (SOAP 1.1) requiere header SOAPAction para aceptar loginCms.
        MimeHeaders headers = message.getMimeHeaders();
        headers.setHeader("SOAPAction", "\"\"");

        message.saveChanges();
        return message;
    }

    private String extractLoginCmsReturn(SOAPMessage response) throws SOAPException {
        SOAPBody body = response.getSOAPBody();
        if (body == null) {
            throw new IllegalStateException("La respuesta SOAP no tiene body");
        }

        if (body.hasFault()) {
            throw new IllegalStateException("Fault SOAP WSAA: " + body.getFault().getFaultString());
        }

        Iterator<?> iterator = body.getChildElements();
        while (iterator.hasNext()) {
            Object node = iterator.next();
            if (node instanceof SOAPBodyElement) {
                SOAPBodyElement bodyElement = (SOAPBodyElement) node;
                Iterator<?> children = bodyElement.getChildElements();
                while (children.hasNext()) {
                    Object child = children.next();
                    if (child instanceof SOAPElement) {
                        SOAPElement element = (SOAPElement) child;
                        if ("loginCmsReturn".equals(element.getLocalName())) {
                            return element.getValue();
                        }
                    }
                }
            }
        }

        throw new IllegalStateException("No se encontro el nodo loginCmsReturn en la respuesta de WSAA");
    }
}
