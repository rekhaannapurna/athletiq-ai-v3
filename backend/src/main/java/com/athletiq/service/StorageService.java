package com.athletiq.service;

import com.athletiq.entity.Video;
import com.athletiq.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage abstraction supporting local disk (development) and S3-compatible object storage
 * (Cloudflare R2, AWS S3, Railway Buckets, MinIO) in production.
 */
@Service
public class StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageService.class);

    public record StoredVideo(String provider, String bucket, String objectKey, String filePath) {}

    private final boolean s3Mode;
    private final Path videoDir;
    private final Path annotatedDir;
    private final String bucket;
    private final Duration defaultPresignTtl;
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    public StorageService(
            @Value("${athletiq.storage.mode:local}") String mode,
            @Value("${athletiq.storage.video-dir}") String videoDirPath,
            @Value("${athletiq.storage.annotated-dir}") String annotatedDirPath,
            @Value("${athletiq.storage.s3.endpoint:}") String endpoint,
            @Value("${athletiq.storage.s3.region:auto}") String region,
            @Value("${athletiq.storage.s3.bucket:}") String bucket,
            @Value("${athletiq.storage.s3.access-key-id:}") String accessKeyId,
            @Value("${athletiq.storage.s3.secret-access-key:}") String secretAccessKey,
            @Value("${athletiq.storage.s3.path-style-access:true}") boolean pathStyleAccess,
            @Value("${athletiq.storage.s3.presign-ttl-seconds:900}") long presignTtlSeconds
    ) {
        this.s3Mode = "s3".equalsIgnoreCase(mode != null ? mode.trim() : "local");
        this.videoDir = Path.of(videoDirPath).toAbsolutePath().normalize();
        this.annotatedDir = Path.of(annotatedDirPath).toAbsolutePath().normalize();
        this.bucket = bucket != null ? bucket.trim() : "";
        this.defaultPresignTtl = Duration.ofSeconds(Math.max(60, presignTtlSeconds));

        try {
            Files.createDirectories(this.videoDir);
            Files.createDirectories(this.annotatedDir);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot create local video storage directories", ex);
        }

        if (this.s3Mode) {
            if (this.bucket.isEmpty() || isBlank(accessKeyId) || isBlank(secretAccessKey)) {
                throw new IllegalStateException("STORAGE_MODE=s3 requires S3_BUCKET, S3_ACCESS_KEY_ID, and S3_SECRET_ACCESS_KEY.");
            }
            StaticCredentialsProvider creds = StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKeyId.trim(), secretAccessKey.trim())
            );
            Region awsRegion = Region.of(!isBlank(region) ? region.trim() : "auto");
            S3Configuration s3Cfg = S3Configuration.builder()
                    .pathStyleAccessEnabled(pathStyleAccess)
                    .build();

            S3ClientBuilder clientBuilder = S3Client.builder()
                    .credentialsProvider(creds)
                    .region(awsRegion)
                    .serviceConfiguration(s3Cfg);

            S3Presigner.Builder presignerBuilder = S3Presigner.builder()
                    .credentialsProvider(creds)
                    .region(awsRegion)
                    .serviceConfiguration(s3Cfg);

            if (!isBlank(endpoint)) {
                URI uri = URI.create(endpoint.trim());
                clientBuilder.endpointOverride(uri);
                presignerBuilder.endpointOverride(uri);
            }

            this.s3Client = clientBuilder.build();
            this.s3Presigner = presignerBuilder.build();
        } else {
            this.s3Client = null;
            this.s3Presigner = null;
        }
    }

    public boolean isS3Mode() {
        return s3Mode;
    }

    public String getBucket() {
        return bucket;
    }

    public Path getAnnotatedDir() {
        return annotatedDir;
    }

    public StoredVideo storeUploadedVideo(Long athleteId, String ext, MultipartFile file) {
        String safeName = "ath_" + athleteId + "_" + UUID.randomUUID() + "." + ext;
        if (s3Mode) {
            String key = "videos/" + safeName;
            String contentType = "mov".equalsIgnoreCase(ext) ? "video/quicktime" : "video/mp4";
            try (InputStream is = file.getInputStream()) {
                PutObjectRequest req = PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType(contentType)
                        .contentLength(file.getSize())
                        .build();
                s3Client.putObject(req, RequestBody.fromInputStream(is, file.getSize()));
            } catch (Exception ex) {
                throw new ApiException(500, "Failed to upload video to object storage.");
            }
            return new StoredVideo("S3", bucket, key, key);
        }

        Path target = videoDir.resolve(safeName);
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception ex) {
            throw new ApiException(500, "Failed to store uploaded video locally.");
        }
        return new StoredVideo("LOCAL", null, null, target.toString());
    }

    public boolean isStoredInS3(Video video) {
        return s3Mode && ("S3".equalsIgnoreCase(video.getStorageProvider()) || !isBlank(video.getObjectKey()));
    }

    public String resolveVideoKey(Video video) {
        return !isBlank(video.getObjectKey()) ? video.getObjectKey() : video.getFilePath();
    }

    public String resolveAnnotatedKey(Video video) {
        return !isBlank(video.getAnnotatedObjectKey()) ? video.getAnnotatedObjectKey() : video.getAnnotatedFilePath();
    }

    public String presignGetUrl(String objectKey, Duration ttl) {
        requireS3Client();
        Duration effectiveTtl = ttl != null ? ttl : defaultPresignTtl;
        GetObjectRequest getReq = GetObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();
        GetObjectPresignRequest presignReq = GetObjectPresignRequest.builder()
                .signatureDuration(effectiveTtl)
                .getObjectRequest(getReq)
                .build();
        return s3Presigner.presignGetObject(presignReq).url().toString();
    }

    public String presignPutUrl(String objectKey, String contentType, Duration ttl) {
        requireS3Client();
        Duration effectiveTtl = ttl != null ? ttl : defaultPresignTtl;
        PutObjectRequest putReq = PutObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .contentType(contentType)
                .build();
        PutObjectPresignRequest presignReq = PutObjectPresignRequest.builder()
                .signatureDuration(effectiveTtl)
                .putObjectRequest(putReq)
                .build();
        return s3Presigner.presignPutObject(presignReq).url().toString();
    }

    public void putBytes(String objectKey, byte[] data, String contentType) {
        requireS3Client();
        PutObjectRequest req = PutObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .contentType(contentType)
                .contentLength((long) data.length)
                .build();
        s3Client.putObject(req, RequestBody.fromBytes(data));
    }

    public Optional<byte[]> getBytes(String objectKey) {
        if (!s3Mode || isBlank(objectKey)) {
            return Optional.empty();
        }
        try {
            ResponseBytes<GetObjectResponse> bytes = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(objectKey).build()
            );
            return Optional.of(bytes.asByteArray());
        } catch (NoSuchKeyException ex) {
            return Optional.empty();
        } catch (Exception ex) {
            log.warn("Failed reading object {} from S3: {}", objectKey, ex.getMessage());
            return Optional.empty();
        }
    }

    public boolean s3ObjectExists(String objectKey) {
        if (!s3Mode || isBlank(objectKey)) {
            return false;
        }
        try {
            s3Client.headObject(HeadObjectRequest.builder().bucket(bucket).key(objectKey).build());
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public void deleteVideoAssets(Video v) {
        if (v == null) return;
        boolean s3Stored = "S3".equalsIgnoreCase(v.getStorageProvider()) || !isBlank(v.getObjectKey());
        if (s3Stored && s3Mode) {
            deleteS3KeyQuietly(resolveVideoKey(v));
            deleteS3KeyQuietly(resolveAnnotatedKey(v));
            deleteS3KeyQuietly(v.getReportObjectKey());
            return;
        }
        deleteLocalQuietly(v.getFilePath());
        deleteLocalQuietly(v.getAnnotatedFilePath());
    }

    private void deleteS3KeyQuietly(String key) {
        if (isBlank(key) || s3Client == null) return;
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (Exception ex) {
            log.warn("Failed to delete S3 object {}: {}", key, ex.getMessage());
        }
    }

    private void deleteLocalQuietly(String path) {
        if (isBlank(path)) return;
        try {
            Files.deleteIfExists(Path.of(path));
        } catch (Exception ignored) {}
    }

    private void requireS3Client() {
        if (!s3Mode || s3Client == null || s3Presigner == null) {
            throw new IllegalStateException("S3 storage operation invoked while STORAGE_MODE is not set to 's3'.");
        }
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
