package ru.itiscl.cloudphoto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

@Component
public class PhotoStorage {

    private final S3Client s3;
    private final String bucket;

    public PhotoStorage(S3Client s3, @Value("${PHOTOS_BUCKET}") String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    public void upload(String photoId, byte[] image) {
        s3.putObject(
            request -> request.bucket(bucket)
                .key("photos/" + photoId)
                .contentType("image/jpeg"),
            RequestBody.fromBytes(image)
        );
    }

    public void delete(String photoId) {
        s3.deleteObject(
            request -> request.bucket(bucket).key("photos/" + photoId)
        );
    }
}
