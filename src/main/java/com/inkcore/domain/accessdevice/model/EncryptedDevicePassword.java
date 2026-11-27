package com.inkcore.domain.accessdevice.model;

import java.util.Arrays;

/**
 * Material cifrado AES-GCM persistido en {@code access_devices}.
 */
public record EncryptedDevicePassword(byte[] ciphertext, byte[] iv, byte[] tag) {

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EncryptedDevicePassword that)) {
            return false;
        }
        return Arrays.equals(ciphertext, that.ciphertext)
                && Arrays.equals(iv, that.iv)
                && Arrays.equals(tag, that.tag);
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(ciphertext);
        result = 31 * result + Arrays.hashCode(iv);
        result = 31 * result + Arrays.hashCode(tag);
        return result;
    }
}