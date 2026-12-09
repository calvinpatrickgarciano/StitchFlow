
package com.stitchflow.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;

@Service
public class CloudinaryGarmentStorage {

    private static final Logger log =
            LoggerFactory.getLogger(CloudinaryGarmentStorage.class);

    private static final Duration CONNECT_TIMEOUT =
            Duration.ofSeconds(10);

    private static final Duration READ_TIMEOUT =
            Duration.ofSeconds(30);

    private final RestClient client;
    private final String cloud;
    private final String apiKey;
    private final String secret;

    public record UploadedImage(
            String publicId,
            String secureUrl
    ) {}

    public CloudinaryGarmentStorage(
            @Value("${CLOUDINARY_CLOUD_NAME:}") String cloud,
            @Value("${CLOUDINARY_API_KEY:}") String apiKey,
            @Value("${CLOUDINARY_API_SECRET:}") String secret) {

        this.cloud = cloud;
        this.apiKey = apiKey;
        this.secret = secret;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);

        this.client = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    public UploadedImage upload(MultipartFile file) {

        if (cloud.isBlank() || apiKey.isBlank() || secret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Cloudinary is not configured on the server");
        }

        try {
            byte[] bytes = file.getBytes();
            String mime = actualMime(bytes);

            if (mime == null ||
                    (!mime.equals(file.getContentType()) &&
                    !"application/octet-stream".equals(
                            file.getContentType()))) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Only real JPEG or PNG garment images are allowed");
            }

            long timestamp = Instant.now().getEpochSecond();

            MultiValueMap<String, Object> fields =
                    new LinkedMultiValueMap<>();

            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return mime.equals("image/png")
                            ? "garment.png"
                            : "garment.jpg";
                }
            };

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(mime));

            fields.add("file", new HttpEntity<>(resource, headers));
            fields.add("timestamp", String.valueOf(timestamp));
            fields.add("api_key", apiKey);
            fields.add(
                    "signature",
                    sha1("timestamp=" + timestamp + secret)
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> result = client.post()
                    .uri("https://api.cloudinary.com/v1_1/"
                            + cloud + "/image/upload")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(fields)
                    .retrieve()
                    .body(Map.class);

            if (result == null ||
                    !(result.get("public_id") instanceof String publicId) ||
                    !(result.get("secure_url") instanceof String secureUrl) ||
                    !secureUrl.startsWith(
                            "https://res.cloudinary.com/")) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Cloudinary returned an invalid image response");
            }

            return new UploadedImage(publicId, secureUrl);

        } catch (IOException | RestClientException ex) {

            log.warn("Garment image upload failed", ex);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Image upload failed. Check Cloudinary and try again");
        }
    }

    // Best-effort cleanup if image upload or database save fails.
    public void deleteQuietly(String publicId) {

        if (publicId == null || publicId.isBlank()) {
            return;
        }

        long timestamp = Instant.now().getEpochSecond();

        MultiValueMap<String, Object> fields =
                new LinkedMultiValueMap<>();

        fields.add("public_id", publicId);
        fields.add("timestamp", String.valueOf(timestamp));
        fields.add("api_key", apiKey);

        fields.add(
                "signature",
                sha1("public_id=" + publicId
                        + "&timestamp=" + timestamp + secret)
        );

        try {
            client.post()
                    .uri("https://api.cloudinary.com/v1_1/"
                            + cloud + "/image/destroy")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(fields)
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientException ex) {
            log.warn(
                    "Could not clean up orphaned Cloudinary image",
                    ex
            );
        }
    }

    private String actualMime(byte[] bytes) {

        if (bytes.length >= 8 &&
                (bytes[0] & 255) == 0x89 &&
                bytes[1] == 'P' &&
                bytes[2] == 'N' &&
                bytes[3] == 'G' &&
                (bytes[4] & 255) == 13 &&
                (bytes[5] & 255) == 10 &&
                (bytes[6] & 255) == 26 &&
                (bytes[7] & 255) == 10) {

            return "image/png";
        }

        if (bytes.length >= 4 &&
                (bytes[0] & 255) == 0xFF &&
                (bytes[1] & 255) == 0xD8 &&
                (bytes[2] & 255) == 0xFF) {

            return "image/jpeg";
        }

        return null;
    }

    private String sha1(String input) {

        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-1")
                            .digest(input.getBytes(
                                    StandardCharsets.UTF_8))
            );

        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(
                    "SHA-1 is required by Java",
                    impossible
            );
        }
    }
}
