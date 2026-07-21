package ar.gob.afip.wsaa;

import java.time.Duration;
import java.time.Instant;

/**
 * Resultado de autenticacion WSAA.
 */
public class AuthCredentials {

    private final String token;
    private final String sign;
    private final Instant expirationTime;

    public AuthCredentials(String token, String sign, Instant expirationTime) {
        this.token = token;
        this.sign = sign;
        this.expirationTime = expirationTime;
    }

    public String getToken() {
        return token;
    }

    public String getSign() {
        return sign;
    }

    public Instant getExpirationTime() {
        return expirationTime;
    }

    /**
     * Indica si el TA sigue vigente considerando un margen de seguridad previo a la expiracion.
     */
    public boolean isValid(Duration safetyMargin) {
        if (expirationTime == null) {
            return false;
        }
        return Instant.now().plus(safetyMargin).isBefore(expirationTime);
    }
}
