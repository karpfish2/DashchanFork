package com.mishiranu.dashchan.ct07;

import android.content.Context;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Enumeration;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * TLS-доверие: системные корни плюс корни из res/raw/roots.pem.
 * В стоковом Android 6.0 нет ISRG Root X1, поэтому без этого Let's Encrypt не проходит.
 * Цепочка и имя хоста проверяются штатными средствами; доверия «всему» нет.
 */
final class Tls {
    private static SSLSocketFactory socketFactory;
    private static boolean initialized;

    private Tls() {}

    static synchronized SSLSocketFactory socketFactory(Context context) {
        if (initialized) {
            return socketFactory;
        }
        initialized = true;
        if (context == null) {
            return null;
        }
        try {
            KeyStore roots = KeyStore.getInstance(KeyStore.getDefaultType());
            roots.load(null, null);
            int bundled = 0;
            try {
                KeyStore system = KeyStore.getInstance("AndroidCAStore");
                system.load(null, null);
                for (Enumeration<String> aliases = system.aliases(); aliases.hasMoreElements(); ) {
                    String alias = aliases.nextElement();
                    Certificate certificate = system.getCertificate(alias);
                    if (certificate != null) {
                        roots.setCertificateEntry(alias, certificate);
                    }
                }
            } catch (Exception ignored) {
                // Без системного хранилища останутся только корни из APK.
            }
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            String pem = readAll(context.getResources().openRawResource(R.raw.roots));
            int position = 0;
            while (true) {
                int begin = pem.indexOf("-----BEGIN CERTIFICATE-----", position);
                if (begin < 0) break;
                int end = pem.indexOf("-----END CERTIFICATE-----", begin);
                if (end < 0) break;
                end += "-----END CERTIFICATE-----".length();
                position = end;
                try {
                    Certificate certificate = factory.generateCertificate(
                            new ByteArrayInputStream(pem.substring(begin, end).getBytes("US-ASCII")));
                    roots.setCertificateEntry("bundled" + bundled++, certificate);
                } catch (Exception ignored) {
                    // Неподдерживаемый Android 6 алгоритм корня — пропускаем.
                }
            }
            TrustManagerFactory managers = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm());
            managers.init(roots);
            X509TrustManager trustManager = null;
            for (TrustManager manager : managers.getTrustManagers()) {
                if (manager instanceof X509TrustManager) {
                    trustManager = (X509TrustManager) manager;
                    break;
                }
            }
            if (trustManager == null) {
                return null;
            }
            SSLContext ssl = SSLContext.getInstance("TLS");
            ssl.init(null, new TrustManager[]{trustManager}, null);
            socketFactory = ssl.getSocketFactory();
        } catch (Exception ignored) {
            socketFactory = null;
        }
        return socketFactory;
    }

    private static String readAll(InputStream input) throws Exception {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return output.toString("US-ASCII");
        } finally {
            input.close();
        }
    }
}
