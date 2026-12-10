// Забезпечує безпечне хешування та перевірку паролів за допомогою PBKDF2WithHmacSHA256.
package com.projectmanagement.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

public final class PasswordHasher {

    private static final int ITERATIONS = 600_000;
    private static final int SALT_LENGTH = 16;
    private static final int KEY_LENGTH = 256;

    private static final String ALGORITHM =
            "PBKDF2WithHmacSHA256";

    private static final String PREFIX =
            "pbkdf2_sha256";

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private PasswordHasher() {
    }

    public static String hash(String password) {

        if (password == null
                || password.length() < 6
                || password.length() > 128) {

            throw new IllegalArgumentException(
                    "Пароль має містити від 6 до 128 символів"
            );
        }

        byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);

        byte[] key = derive(password, salt);

        Base64.Encoder encoder = Base64.getEncoder();

        return PREFIX + "$" + ITERATIONS + "$"
                + encoder.encodeToString(salt) + "$"
                + encoder.encodeToString(key);
    }

    public static boolean verify(
            String password,
            String storedHash
    ) {

        if (password == null
                || password.length() < 6
                || password.length() > 128
                || storedHash == null
                || storedHash.length() > 255) {

            return false;
        }

        try {

            String[] parts = storedHash.split("\\$", -1);

            if (parts.length != 4
                    || !PREFIX.equals(parts[0])
                    || !String.valueOf(ITERATIONS)
                    .equals(parts[1])) {

                return false;
            }

            Base64.Decoder decoder = Base64.getDecoder();

            byte[] salt = decoder.decode(parts[2]);
            byte[] expected = decoder.decode(parts[3]);

            if (salt.length != SALT_LENGTH
                    || expected.length != KEY_LENGTH / 8) {

                return false;
            }

            byte[] actual = derive(password, salt);

            return MessageDigest.isEqual(expected, actual);

        } catch (IllegalArgumentException e) {

            return false;
        }
    }

    private static byte[] derive(
            String password,
            byte[] salt
    ) {

        char[] chars = password.toCharArray();

        PBEKeySpec spec = new PBEKeySpec(
                chars,
                salt,
                ITERATIONS,
                KEY_LENGTH
        );

        try {

            return SecretKeyFactory
                    .getInstance(ALGORITHM)
                    .generateSecret(spec)
                    .getEncoded();

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "Помилка хешування пароля", e
            );

        } finally {

            spec.clearPassword();
            Arrays.fill(chars, '\0');
        }
    }
}