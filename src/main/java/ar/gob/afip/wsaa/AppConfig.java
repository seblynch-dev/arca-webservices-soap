package ar.gob.afip.wsaa;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Carga configuracion desde src/main/resources/application.properties.
 */
public class AppConfig {

    private final Properties properties = new Properties();

    public AppConfig(String propertiesPath) throws IOException {
        String path = (propertiesPath == null || propertiesPath.trim().isEmpty())
                ? "src/main/resources/application.properties"
                : propertiesPath;

        try (InputStream input = new FileInputStream(path)) {
            properties.load(input);
        }
    }

    public String getWsaaEndpoint() {
        return getRequired("wsaa.endpoint");
    }

    public String getService() {
        return getRequired("wsaa.service");
    }

    public String getPkcs12Path() {
        return getRequired("certificate.pkcs12.path");
    }

    public char[] getPkcs12Password() {
        return getRequired("certificate.pkcs12.password").toCharArray();
    }

    public String getPkcs12Alias() {
        return properties.getProperty("certificate.pkcs12.alias", "").trim();
    }

    public long getTraValidityMinutes() {
        String value = properties.getProperty("tra.validity.minutes", "10").trim();
        return Long.parseLong(value);
    }

    public String getTaCacheDir() {
        return properties.getProperty("ta.cache.dir", "ta-cache").trim();
    }

    public long getTaCacheSafetyMarginMinutes() {
        String value = properties.getProperty("ta.cache.safety.margin.minutes", "10").trim();
        return Long.parseLong(value);
    }

    public String getOptionalQueriesMode() {
        return properties.getProperty("ws.optional.queries.mode", "both").trim().toLowerCase();
    }

    public String getConstanciaEndpoint() {
        return properties.getProperty("ws.sr.constancia.endpoint", "").trim();
    }

    public String getConstanciaCuitRepresentada() {
        return properties.getProperty("ws.sr.constancia.cuitRepresentada", "").trim();
    }

    public String getConstanciaIdPersona() {
        return properties.getProperty("ws.sr.constancia.idPersona", "").trim();
    }

    public String getApocEndpoint() {
        return properties.getProperty("ws.apoc.endpoint", "").trim();
    }

    public String getApocCuitDelegado() {
        return properties.getProperty("ws.apoc.cuitDelegado", "").trim();
    }

    public String getApocCuitConsulta() {
        return properties.getProperty("ws.apoc.cuitConsulta", "").trim();
    }

    private String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Falta la propiedad requerida: " + key);
        }
        return value.trim();
    }
}
