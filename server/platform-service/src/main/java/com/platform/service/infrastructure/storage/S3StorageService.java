package com.platform.service.infrastructure.storage;

import com.platform.service.document.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

/**
 * AWS S3 storage service implementation
 * Uses AWS SDK v2 for S3 operations
 */
@Slf4j
public class S3StorageService implements StorageService {

    private final S3Client s3Client;
    private final String bucketName;

    /**
     * Initialize S3 client with credentials from configuration
     *
     * @param providerConfig Configuration map containing region, bucket, accessKeyId, secretAccessKey
     */
    public S3StorageService(Map<String, Object> providerConfig) {
        String region = (String) providerConfig.getOrDefault("region", "us-east-1");
        this.bucketName = (String) providerConfig.get("bucket");
        String accessKeyId = (String) providerConfig.get("accessKeyId");
        String secretAccessKey = (String) providerConfig.get("secretAccessKey");

        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("S3 bucket name is required");
        }
        if (accessKeyId == null || accessKeyId.isBlank()) {
            throw new IllegalArgumentException("AWS access key ID is required");
        }
        if (secretAccessKey == null || secretAccessKey.isBlank()) {
            throw new IllegalArgumentException("AWS secret access key is required");
        }

        AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(accessKeyId, secretAccessKey);

        this.s3Client = S3Client.builder()
            .region(Region.of(region))
            .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
            .build();

        log.info("Initialized S3StorageService: region={}, bucket={}", region, bucketName);
    }

    @Override
    public String store(MultipartFile file, String tenantFolder) throws IOException {
        // Build S3 key: {tenantId}/{yyyy/MM/dd}/{uuid}_{sanitizedName}
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String sanitizedName = sanitizeFileName(file.getOriginalFilename());
        String uniqueName = UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;

        String s3Key = tenantFolder + "/" + datePath + "/" + uniqueName;

        try {
            // Upload file to S3
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();

            s3Client.putObject(
                putObjectRequest,
                RequestBody.fromInputStream(file.getInputStream(), file.getSize())
            );

            log.debug("Stored file in S3: bucket={}, key={}", bucketName, s3Key);
            return s3Key;

        } catch (Exception e) {
            log.error("Failed to upload file to S3: bucket={}, key={}", bucketName, s3Key, e);
            throw new IOException("Failed to upload file to S3", e);
        }
    }

    @Override
    public Resource load(String filePath) throws IOException {
        try {
            // Download file from S3
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(filePath)
                .build();

            byte[] data = s3Client.getObject(getObjectRequest).readAllBytes();

            log.debug("Loaded file from S3: bucket={}, key={}, size={}", bucketName, filePath, data.length);
            return new ByteArrayResource(data);

        } catch (NoSuchKeyException e) {
            throw new IOException("File not found in S3: " + filePath, e);
        } catch (Exception e) {
            log.error("Failed to load file from S3: bucket={}, key={}", bucketName, filePath, e);
            throw new IOException("Failed to load file from S3", e);
        }
    }

    @Override
    public InputStream getInputStream(String filePath) throws IOException {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(filePath)
                .build();

            byte[] data = s3Client.getObject(getObjectRequest).readAllBytes();
            return new ByteArrayInputStream(data);

        } catch (NoSuchKeyException e) {
            throw new IOException("File not found in S3: " + filePath, e);
        } catch (Exception e) {
            log.error("Failed to get input stream from S3: bucket={}, key={}", bucketName, filePath, e);
            throw new IOException("Failed to get input stream from S3", e);
        }
    }

    @Override
    public void delete(String filePath) throws IOException {
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(filePath)
                .build();

            s3Client.deleteObject(deleteObjectRequest);

            log.debug("Deleted file from S3: bucket={}, key={}", bucketName, filePath);

        } catch (Exception e) {
            log.error("Failed to delete file from S3: bucket={}, key={}", bucketName, filePath, e);
            throw new IOException("Failed to delete file from S3", e);
        }
    }

    @Override
    public boolean exists(String filePath) {
        try {
            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                .bucket(bucketName)
                .key(filePath)
                .build();

            s3Client.headObject(headObjectRequest);
            return true;

        } catch (NoSuchKeyException e) {
            return false;
        } catch (Exception e) {
            log.error("Failed to check file existence in S3: bucket={}, key={}", bucketName, filePath, e);
            return false;
        }
    }

    @Override
    public String getProviderType() {
        return "AWS_S3";
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "unnamed";
        }
        // Remove dangerous characters
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
