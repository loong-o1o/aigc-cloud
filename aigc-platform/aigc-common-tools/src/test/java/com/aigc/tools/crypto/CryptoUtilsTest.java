package com.aigc.tools.crypto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CryptoUtils 加解密工具测试")
class CryptoUtilsTest {

    private static final String AES_KEY = "aigc-platform-key"; // 17字节，测试用

    @Test
    @DisplayName("AES加密后可正确解密")
    void aesEncryptAndDecrypt() {
        // 使用32字节密钥
        String key = "aigc-platform-secret-key-32bytes";
        String plaintext = "这是一段需要加密的API Key: sk-abc123";

        String encrypted = CryptoUtils.aesEncrypt(plaintext, key);
        assertThat(encrypted).isNotBlank();
        assertThat(encrypted).isNotEqualTo(plaintext);

        String decrypted = CryptoUtils.aesDecrypt(encrypted, key);
        assertThat(decrypted).isEqualTo(plaintext);
    }

    @Test
    @DisplayName("相同明文每次加密结果不同（GCM随机IV）")
    void aesEncryptProducesDifferentCiphertexts() {
        String key = "aigc-platform-secret-key-32bytes";
        String plaintext = "same plaintext";

        String encrypted1 = CryptoUtils.aesEncrypt(plaintext, key);
        String encrypted2 = CryptoUtils.aesEncrypt(plaintext, key);

        assertThat(encrypted1).isNotEqualTo(encrypted2);
        // 但解密结果相同
        assertThat(CryptoUtils.aesDecrypt(encrypted1, key)).isEqualTo(plaintext);
        assertThat(CryptoUtils.aesDecrypt(encrypted2, key)).isEqualTo(plaintext);
    }

    @Test
    @DisplayName("MD5哈希结果固定长度32位")
    void md5HashLength() {
        String hash = CryptoUtils.md5("test");
        assertThat(hash).hasSize(32);
        assertThat(hash).isEqualTo(CryptoUtils.md5("test")); // 幂等
    }

    @Test
    @DisplayName("SHA256哈希结果固定长度64位")
    void sha256HashLength() {
        String hash = CryptoUtils.sha256("test");
        assertThat(hash).hasSize(64);
        assertThat(hash).isEqualTo(CryptoUtils.sha256("test")); // 幂等
    }
}
