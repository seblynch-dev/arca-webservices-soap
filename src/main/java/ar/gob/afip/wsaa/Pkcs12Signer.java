package ar.gob.afip.wsaa;

import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;

import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Enumeration;
import java.util.List;

/**
 * Firma el TRA usando un certificado PKCS#12 y devuelve CMS/PKCS#7 en Base64.
 */
public class Pkcs12Signer {

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    public String signTra(String traXml, String pkcs12Path, char[] password, String alias) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(pkcs12Path)) {
            keyStore.load(fis, password);
        }

        String resolvedAlias = resolveAlias(keyStore, alias);
        PrivateKey privateKey = (PrivateKey) keyStore.getKey(resolvedAlias, password);
        X509Certificate cert = (X509Certificate) keyStore.getCertificate(resolvedAlias);

        if (privateKey == null || cert == null) {
            throw new IllegalStateException("No se encontro clave privada y certificado para alias: " + resolvedAlias);
        }

        List<X509Certificate> certList = new ArrayList<X509Certificate>();
        certList.add(cert);

        CMSSignedDataGenerator generator = new CMSSignedDataGenerator();
        ContentSigner contentSigner = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                .build(privateKey);

        generator.addSignerInfoGenerator(
                new JcaSignerInfoGeneratorBuilder(
                        new JcaDigestCalculatorProviderBuilder()
                                .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                                .build())
                        .build(contentSigner, cert));

        generator.addCertificates(new JcaCertStore(certList));

        CMSProcessableByteArray data = new CMSProcessableByteArray(traXml.getBytes(StandardCharsets.UTF_8));
        CMSSignedData signedData = generator.generate(data, true);
        byte[] cmsBytes = signedData.getEncoded();

        return Base64.getEncoder().encodeToString(cmsBytes);
    }

    private String resolveAlias(KeyStore keyStore, String alias) throws Exception {
        if (alias != null && !alias.trim().isEmpty()) {
            return alias.trim();
        }

        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            String currentAlias = aliases.nextElement();
            if (keyStore.isKeyEntry(currentAlias)) {
                return currentAlias;
            }
        }

        throw new IllegalStateException("No se encontro un alias con clave privada dentro del PKCS#12");
    }
}
