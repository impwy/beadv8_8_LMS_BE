package com.hapbang.lecture.global.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class S3StoragePropertiesTest {

    @Test
    @DisplayName("버킷 이름이 없으면 시작하지 않는다")
    void requiresBucket() {
        assertThatThrownBy(() -> properties("", "dev", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("bucket");
    }

    @Test
    @DisplayName("key prefix는 '/'로 시작하거나 끝날 수 없다")
    void rejectsSlashInKeyPrefix() {
        assertThatThrownBy(() -> properties("bucket", "dev/", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> properties("bucket", "/dev", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("endpoint가 있을 때만 S3 호환 서버로 보낸다")
    void usesEndpoint() {
        assertThat(properties("bucket", "local", "http://localhost:9090").usesEndpoint()).isTrue();
        assertThat(properties("bucket", "dev", "").usesEndpoint()).isFalse();
        assertThat(properties("bucket", "dev", null).usesEndpoint()).isFalse();
    }

    @Test
    @DisplayName("access key와 secret key가 함께 있을 때만 그 키로 서명한다")
    void staticKey() {
        assertThat(new S3StorageProperties("bucket", "ap-northeast-2", "prod", "https://s3.example", "ak", "sk")
                .hasStaticKey()).isTrue();
        assertThat(new S3StorageProperties("bucket", "ap-northeast-2", "prod", "https://s3.example", "", "")
                .hasStaticKey()).isFalse();
    }

    @Test
    @DisplayName("access key와 secret key 중 하나만 있으면 시작하지 않는다")
    void rejectsHalfKey() {
        assertThatThrownBy(() -> new S3StorageProperties("bucket", "ap-northeast-2", "prod", "https://s3.example", "ak", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("secret-key");
        assertThatThrownBy(() -> new S3StorageProperties("bucket", "ap-northeast-2", "prod", "https://s3.example", null, "sk"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private S3StorageProperties properties(String bucket, String keyPrefix, String endpoint) {
        return new S3StorageProperties(bucket, "ap-northeast-2", keyPrefix, endpoint, null, null);
    }
}
