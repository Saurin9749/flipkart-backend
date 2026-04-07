package com.flipkart.product.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class S3Service {

    @Value("${aws.s3.bucket}")
    private String bucketName;

    @Value("${aws.region}")
    private String region;

    @Value("${aws.access-key}")
    private String accessKey;

    @Value("${aws.secret-key}")
    private String secretKey;

    private S3Client s3Client;

    @PostConstruct
    public void init() {
        if (accessKey != null && !accessKey.isBlank()) {
            s3Client = S3Client.builder()
                    .region(Region.of(region))
                    .credentialsProvider(StaticCredentialsProvider.create(
                            AwsBasicCredentials.create(accessKey, secretKey)))
                    .build();
            log.info("S3 client initialized for bucket: {} in region: {}", bucketName, region);
        } else {
            log.warn("AWS credentials not configured. S3 uploads will be skipped.");
        }
    }

    public String uploadProductImage(String productId, MultipartFile file) throws IOException {
        validateImageFile(file);
        if (s3Client == null) {
            log.warn("S3 not configured. Returning placeholder URL.");
            return "https://placeholder.flipkart.com/products/" + productId + "/" + UUID.randomUUID();
        }

        String extension = getExtension(file.getOriginalFilename());
        String key = String.format("products/%s/%s.%s", productId, UUID.randomUUID(), extension);

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();

        s3Client.putObject(putRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        String imageUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", bucketName, region, key);
        log.info("Uploaded image for product {} → {}", productId, imageUrl);
        return imageUrl;
    }

    public List<String> uploadProductImages(String productId, List<MultipartFile> files) throws IOException {
        if (files.size() > 8) {
            throw new IllegalArgumentException("Maximum 8 images allowed per product");
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            urls.add(uploadProductImage(productId, file));
        }
        return urls;
    }

    public void deleteProductImage(String imageUrl) {
        if (s3Client == null || imageUrl == null) return;
        try {
            // Extract key from URL: https://bucket.s3.region.amazonaws.com/key
            String key = imageUrl.substring(imageUrl.indexOf(".amazonaws.com/") + 15);
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build());
            log.info("Deleted image from S3: {}", key);
        } catch (Exception e) {
            log.error("Failed to delete image {}: {}", imageUrl, e.getMessage());
        }
    }

    public void deleteAllProductImages(String productId) {
        if (s3Client == null) return;
        try {
            String prefix = "products/" + productId + "/";
            ListObjectsV2Response response = s3Client.listObjectsV2(
                    ListObjectsV2Request.builder().bucket(bucketName).prefix(prefix).build());

            if (!response.contents().isEmpty()) {
                List<ObjectIdentifier> keys = response.contents().stream()
                        .map(o -> ObjectIdentifier.builder().key(o.key()).build())
                        .toList();

                s3Client.deleteObjects(DeleteObjectsRequest.builder()
                        .bucket(bucketName)
                        .delete(Delete.builder().objects(keys).build())
                        .build());
                log.info("Deleted {} images for product {}", keys.size(), productId);
            }
        } catch (Exception e) {
            log.error("Failed to delete all images for product {}: {}", productId, e.getMessage());
        }
    }

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Only image files are allowed (jpg, png, webp)");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("File size must be less than 10MB");
        }
    }

    private String getExtension(String filename) {
        if (filename != null && filename.contains(".")) {
            return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        }
        return "jpg";
    }
}
