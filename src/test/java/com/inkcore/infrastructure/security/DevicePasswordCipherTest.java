package com.inkcore.infrastructure.security;

import com.inkcore.domain.accessdevice.model.EncryptedDevicePassword;
import com.inkcore.infrastructure.config.DeviceProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class DevicePasswordCipherTest {

    private DevicePasswordCipher cipher;

    @BeforeEach
    void setUp() {
        DeviceProperties props = new DeviceProperties();
        props.setSecretKeyHex("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef");
        cipher = new DevicePasswordCipher(props);
    }

    @Test
    void encryptDecryptRoundTrip() {
        String plain = "hikvision-admin-secret";
        EncryptedDevicePassword enc = cipher.encrypt(plain);
        assertEquals(plain, cipher.decrypt(enc));
    }

    @Test
    void encryptProducesUniqueIv() {
        EncryptedDevicePassword a = cipher.encrypt("same");
        EncryptedDevicePassword b = cipher.encrypt("same");
        assertNotEquals(a, b);
        assertEquals("same", cipher.decrypt(a));
        assertEquals("same", cipher.decrypt(b));
    }
}