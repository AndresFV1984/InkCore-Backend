package com.inkcore.infrastructure.security;

import com.inkcore.domain.accessdevice.model.EncryptedDevicePassword;
import com.inkcore.infrastructure.config.DeviceProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Cifrado AES-256-GCM para contraseñas de terminales (nunca en texto plano en BD ni API).
 */
@Component
public class DevicePasswordCipher {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    private final byte[] secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public DevicePasswordCipher(DeviceProperties properties) {
        this.secretKey = decodeKey(properties.getSecretKeyHex());
    }

    public EncryptedDevicePassword encrypt(String plaintext) {
        if (plaintext == null || plaintext.isBlank()) {
            throw new IllegalArgumentException("La contraseña del dispositivo es obligatoria");
        }
        byte[] iv = new byte[IV_BYTES];
        secureRandom.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(secretKey, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] combined = cipher.doFinal(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            int tagLen = 16;
            int cipherLen = combined.length - tagLen;
            byte[] ciphertext = new byte[cipherLen];
            byte[] tag = new byte[tagLen];
            System.arraycopy(combined, 0, ciphertext, 0, cipherLen);
            System.arraycopy(combined, cipherLen, tag, 0, tagLen);
            return new EncryptedDevicePassword(ciphertext, iv, tag);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo cifrar la contraseña del dispositivo", ex);
        }
    }

    public String decrypt(EncryptedDevicePassword encrypted) {
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            byte[] iv = encrypted.iv();
            byte[] combined = new byte[encrypted.ciphertext().length + encrypted.tag().length];
            System.arraycopy(encrypted.ciphertext(), 0, combined, 0, encrypted.ciphertext().length);
            System.arraycopy(encrypted.tag(), 0, combined, encrypted.ciphertext().length, encrypted.tag().length);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(secretKey, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plain = cipher.doFinal(combined);
            return new String(plain, java.nio.charset.StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo descifrar la contraseña del dispositivo", ex);
        }
    }

    private static byte[] decodeKey(String hex) {
        if (hex == null || hex.isBlank()) {
            throw new IllegalStateException("inkcore.devices.secret-key-hex (DEVICE_SECRET_KEY) es obligatorio");
        }
        String normalized = hex.trim();
        if (normalized.length() != 64) {
            throw new IllegalStateException("DEVICE_SECRET_KEY debe ser 64 caracteres hex (32 bytes)");
        }
        return HexFormat.of().parseHex(normalized);
    }
}