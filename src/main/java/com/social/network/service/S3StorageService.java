package com.social.network.services.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class S3StorageService {

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp",
            "image/gif"
    );

    private final String bucketName;
    private final String region;
    private final S3Client s3Client;

    public S3StorageService(
            @Value("${application.aws.s3.bucket:}") String bucketName,
            @Value("${application.aws.s3.region:}") String region,
            @Value("${application.aws.s3.access-key:}") String accessKey,
            @Value("${application.aws.s3.secret-key:}") String secretKey
    ) {
        this.bucketName = bucketName;
        this.region = region;

        if (bucketName.isBlank() || region.isBlank() || accessKey.isBlank() || secretKey.isBlank()) {
            this.s3Client = null;
            return;
        }

        this.s3Client = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .build();
    }

    public UploadedFile uploadImage(String folder, String originalFilename, String contentType, byte[] bytes) {
        if (s3Client == null) {
            throw new RuntimeException("AWS S3 is not configured on server");
        }

        if (bytes == null || bytes.length == 0) {
            throw new RuntimeException("File cannot be empty");
        }

        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new RuntimeException("Only image files are allowed");
        }

        String extension = extractExtension(originalFilename);
        String safeFolder = (folder == null || folder.isBlank()) ? "chat" : folder.trim().toLowerCase(Locale.ROOT);
        String datePrefix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String key = safeFolder + "/" + datePrefix + "/" + UUID.randomUUID() + extension;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(bytes));

        String url = "https://" + bucketName + ".s3." + region + ".amazonaws.com/" + key;
        return new UploadedFile(key, url);
    }

    private String extractExtension(String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }

        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            return "";
        }

        String extension = filename.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (extension.length() > 8) {
            return "";
        }

        return extension;
    }

    public record UploadedFile(String key, String url) {
    }
}
