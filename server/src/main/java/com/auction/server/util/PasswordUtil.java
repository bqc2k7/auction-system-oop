package com.auction.server.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

public final class PasswordUtil {
    private PasswordUtil() {}

    // SHA-256 tạo hash 256-bit ổn định và khó đảo ngược hơn
// String.hashCode().
//
// Không dùng hashCode() cho password vì:
// - collision dễ xảy ra
// - output nhỏ (32-bit)
// - không thiết kế cho cryptography
//
// Production nên dùng thuật toán password hashing chuyên dụng
// như bcrypt, scrypt hoặc Argon2.
    public static String hashPassword(String password) {
        Objects.requireNonNull(password, "password");

        try {
            MessageDigest md =
                MessageDigest.getInstance("SHA-256");

            byte[] hashBytes =
                md.digest(
                    password.getBytes(StandardCharsets.UTF_8)
                );

            StringBuilder sb =
                new StringBuilder();

            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }

            return sb.toString();

        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(
                "SHA-256 algorithm not found",
                e
            );
        }
    }
}
