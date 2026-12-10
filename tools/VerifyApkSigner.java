import com.android.apksig.ApkVerifier;
import java.io.File;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class VerifyApkSigner {
    public static void main(String[] args) throws Exception {
        ApkVerifier.Result result = new ApkVerifier.Builder(new File(args[0])).build().verify();
        if (!result.isVerified() || result.getSignerCertificates().size() != 1) {
            throw new IllegalStateException("APK signature verification or signer count failed");
        }
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(result.getSignerCertificates().get(0).getEncoded()));
        if (!actual.equalsIgnoreCase(args[1])) {
            throw new IllegalStateException("APK signer certificate does not match owner key");
        }
        System.out.println("APK signing certificate SHA-256: " + actual);
    }
}
