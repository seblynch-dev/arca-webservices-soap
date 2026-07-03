# arca-webservices-soap

Ejemplo Java SE puro para autenticarse contra WSAA (ARCA/AFIP), obtener `Token` y `Sign`, y usarlos luego en otros servicios como `WS_SR_constancia_inscripcion`.

Basado en la documentacion oficial:

- https://www.arca.gob.ar/ws/documentacion/wsaa.asp

## Requisitos

- Java 8 o superior
- Maven 3.8+
- Certificado con clave privada en formato PKCS#12 (`.p12` o `.pfx`)
- Permisos habilitados en ARCA/AFIP para WSAA y el servicio destino

## Estructura del proyecto

```text
src/main/java/ar/gob/afip/wsaa/
	AppConfig.java
	LoginTicketRequestGenerator.java
	Pkcs12Signer.java
	WSAAClient.java
	WSConstanciaInscripcionClient.java
	WSApocClient.java
	AuthResponseParser.java
	AuthCredentials.java
	Main.java

src/main/resources/
	application.properties
```

## Configuracion

Editar `src/main/resources/application.properties`:

```properties
# Endpoint WSAA (homologacion o produccion)
wsaa.endpoint=https://wsaahomo.afip.gov.ar/ws/services/LoginCms
# wsaa.endpoint=https://wsaa.afip.gov.ar/ws/services/LoginCms

# Servicio destino para el cual se solicita el Ticket de Acceso
wsaa.service=ws_sr_constancia_inscripcion

# Certificado con clave privada en formato PKCS#12
certificate.pkcs12.path=certs/certificado.p12
certificate.pkcs12.password=CAMBIAR_PASSWORD

# Alias opcional dentro del PKCS#12
certificate.pkcs12.alias=

# Minutos de validez del TRA
tra.validity.minutes=10

# Consultas opcionales luego de WSAA: constancia | wsapoc | both | none
ws.optional.queries.mode=both

# WS_SR_constancia_inscripcion (opcional)
ws.sr.constancia.endpoint=https://awshomo.afip.gov.ar/sr-padron/webservices/personaServiceA5
ws.sr.constancia.cuitRepresentada=20123456789
ws.sr.constancia.idPersona=20123456789

# Padron apocrifos wsapoc (opcional)
ws.apoc.endpoint=https://eapoc-ws-qaext.afip.gob.ar/Service.asmx
ws.apoc.cuitDelegado=20123456789
ws.apoc.cuitConsulta=20123456789
```

## Flujo implementado

1. Generacion de TRA (XML)
2. Firma CMS/PKCS#7 del TRA usando PKCS#12
3. Invocacion SOAP `loginCms` contra WSAA
4. Parseo de `loginTicketResponse` para extraer `token` y `sign`
5. (Opcional) Invocacion a `WS_SR_constancia_inscripcion.getPersona`
6. (Opcional) Invocacion a `wsapoc.GetPublicacionAPOC`

## Ejemplo de TRA generado

El formato generado por `LoginTicketRequestGenerator` es:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<loginTicketRequest version="1.0">
	<header>
		<uniqueId>1720000000</uniqueId>
		<generationTime>2026-07-03T11:30:00Z</generationTime>
		<expirationTime>2026-07-03T11:40:00Z</expirationTime>
	</header>
	<service>ws_sr_constancia_inscripcion</service>
</loginTicketRequest>
```

## Compilar

```bash
mvn clean package
```

## Ejecutar

```bash
mvn -q exec:java -Dexec.mainClass="ar.gob.afip.wsaa.Main"
```

El `main` ejecuta consultas opcionales segun `ws.optional.queries.mode`:

- `constancia`: solo `getPersona(...)`
- `wsapoc`: solo `GetPublicacionAPOC(...)`
- `both`: ejecuta ambas
- `none`: no ejecuta consultas opcionales

Si completas propiedades de constancia en `application.properties`, el `main` tambien llama:

- `getPersona(token, sign, cuitRepresentada, idPersona)`

Si completas propiedades de wsapoc en `application.properties`, el `main` tambien llama:

- `GetPublicacionAPOC(Credencial, cuit)`

y muestra el XML de respuesta en consola.

Opcionalmente, se puede pasar la ruta de properties como argumento:

```bash
mvn -q exec:java -Dexec.mainClass="ar.gob.afip.wsaa.Main" -Dexec.args="/ruta/a/application.properties"
```

## Salida esperada (ejemplo)

```text
TRA generado:
<?xml version="1.0" encoding="UTF-8"?><loginTicketRequest version="1.0">...</loginTicketRequest>

Autenticacion WSAA OK
TOKEN:
eyJhbGciOi...

SIGN:
MIIKQwYJKoZIhvcN...

Respuesta WS_SR_constancia_inscripcion (getPersona):
<?xml version="1.0" encoding="UTF-8"?><return>...</return>
```

## Notas

- El ejemplo es minimalista y sin frameworks (solo Java SE + SAAJ + BouncyCastle).
- Si usas Java 11+, este proyecto ya incluye implementacion SAAJ en dependencias.
- Si en tu entorno el algoritmo requerido difiere, revisa `Pkcs12Signer` para ajustar el `ContentSigner`.
