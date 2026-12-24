package utils;

import java.security.*;
import java.util.*;

import javax.crypto.*;
import javax.crypto.spec.*;

public final class Passwords {
    private static byte[] derive(String p, byte[] salt) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(p.toCharArray(), salt, 600000, 256))
                    .getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String hash(String p) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt)
                + ":"
                + Base64.getEncoder().encodeToString(derive(p, salt));
    }

    public static boolean verify(String p, String h) {
        String[] a = h.split(":");
        return MessageDigest.isEqual(
                derive(p, Base64.getDecoder().decode(a[0])), Base64.getDecoder().decode(a[1]));
    }
}
