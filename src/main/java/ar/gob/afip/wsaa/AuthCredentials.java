package ar.gob.afip.wsaa;

/**
 * Resultado de autenticacion WSAA.
 */
public class AuthCredentials {

    private final String token;
    private final String sign;

    public AuthCredentials(String token, String sign) {
        this.token = token;
        this.sign = sign;
    }

    public String getToken() {
        return token;
    }

    public String getSign() {
        return sign;
    }
}
