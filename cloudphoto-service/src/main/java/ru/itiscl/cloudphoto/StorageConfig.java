package ru.itiscl.cloudphoto;

import java.net.URI;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

@Configuration
public class StorageConfig {

    @Bean
    public S3Client s3Client() {
        return S3Client.builder()
                .endpointOverride(
                    URI.create("https://storage.yandexcloud.net")
                )
                .region(Region.of("ru-central1"))
                .credentialsProvider(
                    EnvironmentVariableCredentialsProvider.create()
                )
                .serviceConfiguration(
                    S3Configuration.builder()
                            .pathStyleAccessEnabled(true)
                            .build()
                )
                .build();
    }
}
