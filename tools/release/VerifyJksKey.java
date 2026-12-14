import java.io.FileInputStream;
import java.security.Key;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.Certificate;

/**
 * Verifies MineralAtlas JKS keystore opening, private key recovery, and exact X.509 SHA-256
 * fingerprint using process-scoped environment variables (never command-line password arguments).
 */
public class VerifyJksKey {
    public static void main(String[] args) throws Exception {
        String ksPath = System.getenv("MA_TMP_KS");
        String alias = System.getenv("MA_TMP_ALIAS");
        String sp = System.getenv("MA_TMP_SP");
        String kp = System.getenv("MA_TMP_KP");
        String expected = System.getenv("MA_TMP_SHA256");

        KeyStore ks = KeyStore.getInstance("JKS");
        try (FileInputStream fis = new FileInputStream(ksPath)) {
            ks.load(fis, sp.toCharArray());
        }
        if (!ks.containsAlias(alias)) {
            System.err.println("Alias not found in keystore: " + alias);
            System.exit(2);
        }
        Key key = ks.getKey(alias, kp.toCharArray());
        if (key == null) {
            System.err.println("Private key could not be recovered for alias: " + alias);
            System.exit(3);
        }
        Certificate cert = ks.getCertificate(alias);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(cert.getEncoded());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digest.length; i++) {
            if (i > 0) sb.append(':');
            sb.append(String.format("%02X", digest[i]));
        }
        String actual = sb.toString();
        if (!actual.equalsIgnoreCase(expected)) {
            System.err.println("SHA-256 mismatch: expected " + expected + " got " + actual);
            System.exit(4);
        }
        System.out.println("VERIFIED_KEY_AND_CERT=" + actual);
    }
}
