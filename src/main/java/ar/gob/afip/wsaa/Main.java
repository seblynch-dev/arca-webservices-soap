package ar.gob.afip.wsaa;

/**
 * Ejecucion end-to-end del flujo WSAA:
 * 1) Genera TRA
 * 2) Firma CMS
 * 3) Invoca loginCms
 * 4) Extrae Token y Sign
 */
public class Main {

    public static void main(String[] args) {
        String configPath = args.length > 0 ? args[0] : "src/main/resources/application.properties";

        try {
            AppConfig config = new AppConfig(configPath);

            LoginTicketRequestGenerator traGenerator = new LoginTicketRequestGenerator();
            String traXml = traGenerator.generate(config.getService(), config.getTraValidityMinutes());

            System.out.println("TRA generado:");
            System.out.println(traXml);

            Pkcs12Signer signer = new Pkcs12Signer();
            String cmsBase64 = signer.signTra(
                    traXml,
                    config.getPkcs12Path(),
                    config.getPkcs12Password(),
                    config.getPkcs12Alias());

            WSAAClient wsaaClient = new WSAAClient();
            String loginTicketResponseXml = wsaaClient.loginCms(config.getWsaaEndpoint(), cmsBase64);

            AuthResponseParser parser = new AuthResponseParser();
            AuthCredentials credentials = parser.parse(loginTicketResponseXml);

            System.out.println("\nAutenticacion WSAA OK");
            System.out.println("TOKEN:\n" + credentials.getToken());
            System.out.println("\nSIGN:\n" + credentials.getSign());

            // Paso opcional: consumo de WS_SR_constancia_inscripcion.
            executeConstanciaQueryIfConfigured(config, credentials);
        } catch (Exception e) {
            System.err.println("Error ejecutando autenticacion WSAA: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void executeConstanciaQueryIfConfigured(AppConfig config, AuthCredentials credentials) throws Exception {
        String endpoint = config.getConstanciaEndpoint();
        String cuitRepresentada = config.getConstanciaCuitRepresentada();
        String idPersona = config.getConstanciaIdPersona();

        if (endpoint.isEmpty() || cuitRepresentada.isEmpty() || idPersona.isEmpty()) {
            System.out.println("\nConsulta WS_SR_constancia_inscripcion omitida (faltan propiedades opcionales).");
            return;
        }

        WSConstanciaInscripcionClient constanciaClient = new WSConstanciaInscripcionClient();
        String responseXml = constanciaClient.getPersona(endpoint, credentials, cuitRepresentada, idPersona);

        System.out.println("\nRespuesta WS_SR_constancia_inscripcion (getPersona):");
        System.out.println(responseXml);
    }
}
