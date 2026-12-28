package com.hapbang.lecture.global.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * S3 설정 (hapbang.storage.s3.*).
 *
 * @param bucket    버킷 이름. 공개 레포라 서버는 환경 변수(S3_BUCKET)로만 받는다
 * @param region    리전
 * @param keyPrefix 환경 구분 prefix(local·dev·prod). 모든 object key 앞에 붙는다
 * @param endpoint  S3 호환 서버 주소(로컬 S3Mock, 자체 호스팅 Garage). 비어 있으면 AWS S3를 쓴다
 * @param accessKey S3 호환 서버의 access key. secretKey와 함께 둘 다 있거나 둘 다 없어야 한다
 * @param secretKey S3 호환 서버의 secret key
 */
@ConfigurationProperties("hapbang.storage.s3")
record S3StorageProperties(
        String bucket,
        String region,
        String keyPrefix,
        String endpoint,
        String accessKey,
        String secretKey
) {

    S3StorageProperties {
        requireText(bucket, "bucket");
        requireText(region, "region");
        requireText(keyPrefix, "key-prefix");
        if (keyPrefix.startsWith("/") || keyPrefix.endsWith("/")) {
            throw new IllegalArgumentException("hapbang.storage.s3.key-prefix는 '/'로 시작하거나 끝날 수 없습니다: " + keyPrefix);
        }
        if (hasText(accessKey) != hasText(secretKey)) {
            throw new IllegalArgumentException("hapbang.storage.s3.access-key와 secret-key는 둘 다 있거나 둘 다 없어야 합니다.");
        }
    }

    boolean usesEndpoint() {
        return hasText(endpoint);
    }

    boolean hasStaticKey() {
        return hasText(accessKey);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("hapbang.storage.s3." + name + " 설정이 필요합니다.");
        }
    }
}
