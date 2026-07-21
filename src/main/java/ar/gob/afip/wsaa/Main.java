package ar.gob.afip.wsaa;

import java.time.Duration;

/**
 * Ejecucion end-to-end del flujo WSAA:
 * 1) Reutiliza el TA cacheado si sigue vigente
 * 2) Si no hay TA valido: genera TRA, firma CMS, invoca loginCms
 * 3) Extrae Token y Sign
 */
public class Main {

    public static void main(String[] args) {
        String configPath = args.length > 0 ? args[0] : "src/main/resources/application.properties";

        try {
            AppConfig config = new AppConfig(configPath);

            AuthCredentials credentials = obtainCredentials(config);

            System.out.println("\nAutenticacion WSAA OK");
            System.out.println("TOKEN:\n" + credentials.getToken());
            System.out.println("\nSIGN:\n" + credentials.getSign());
            if (credentials.getExpirationTime() != null) {
                System.out.println("\nTA valido hasta: " + credentials.getExpirationTime());
            }

            executeOptionalQueries(config, credentials);
        } catch (Exception e) {
            System.err.println("Error ejecutando autenticacion WSAA: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }

    /**
     * Devuelve credenciales validas: reutiliza el TA cacheado si sigue vigente y solo
     * solicita uno nuevo a WSAA cuando es necesario. Esto evita el fault
     * "El CEE ya posee un TA valido para el acceso al WSN solicitado".
     */
    private static AuthCredentials obtainCredentials(AppConfig config) throws Exception {
        String service = config.getService();
        Duration safetyMargin = Duration.ofMinutes(config.getTaCacheSafetyMarginMinutes());

        TokenCache tokenCache = new TokenCache(config.getTaCacheDir());
        AuthResponseParser parser = new AuthResponseParser();

        String cachedResponseXml = tokenCache.load(service);
        if (cachedResponseXml != null) {
            try {
                AuthCredentials cached = parser.parse(cachedResponseXml);
                if (cached.isValid(safetyMargin)) {
                    System.out.println("TA cacheado vigente reutilizado para el servicio: " + service);
                    return cached;
                }
                System.out.println("TA cacheado vencido o proximo a expirar. Se solicitara uno nuevo.");
            } catch (Exception e) {
                System.out.println("No se pudo leer el TA cacheado (" + e.getMessage() + "). Se solicitara uno nuevo.");
            }
        }

        return requestNewCredentials(config, tokenCache, parser);
    }

    private static AuthCredentials requestNewCredentials(AppConfig config, TokenCache tokenCache, AuthResponseParser parser)
            throws Exception {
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

        AuthCredentials credentials = parser.parse(loginTicketResponseXml);
        tokenCache.save(config.getService(), loginTicketResponseXml);

        return credentials;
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

    private static void executeOptionalQueries(AppConfig config, AuthCredentials credentials) throws Exception {
        String mode = config.getOptionalQueriesMode();

        if ("constancia".equals(mode)) {
            executeConstanciaQueryIfConfigured(config, credentials);
            return;
        }

        if ("wsapoc".equals(mode) || "apoc".equals(mode)) {
            executeApocQueryIfConfigured(config, credentials);
            return;
        }

        if ("both".equals(mode)) {
            executeConstanciaQueryIfConfigured(config, credentials);
            executeApocQueryIfConfigured(config, credentials);
            return;
        }

        if ("none".equals(mode)) {
            System.out.println("\nConsultas opcionales omitidas por configuracion (ws.optional.queries.mode=none).");
            return;
        }

        System.out.println("\nValor no valido para ws.optional.queries.mode: " + mode);
        System.out.println("Valores soportados: constancia, wsapoc, both, none.");
    }

    private static void executeApocQueryIfConfigured(AppConfig config, AuthCredentials credentials) throws Exception {
        String endpoint = config.getApocEndpoint();
        String cuitDelegado = config.getApocCuitDelegado();
        String cuitConsulta = config.getApocCuitConsulta();

        if (endpoint.isEmpty() || cuitDelegado.isEmpty() || cuitConsulta.isEmpty()) {
            System.out.println("\nConsulta wsapoc omitida (faltan propiedades opcionales).");
            return;
        }

        WSApocClient apocClient = new WSApocClient();
        String responseXml = apocClient.getPublicacionAPOC(endpoint, credentials, cuitDelegado, cuitConsulta);

        System.out.println("\nRespuesta wsapoc (GetPublicacionAPOC):");
        System.out.println(responseXml);
    }
}
