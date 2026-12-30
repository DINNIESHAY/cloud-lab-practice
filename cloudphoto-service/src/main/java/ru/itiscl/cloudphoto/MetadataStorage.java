package ru.itiscl.cloudphoto;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

@Component
public class MetadataStorage {

    private final S3Client s3;
    private final String bucket;

    public MetadataStorage(S3Client s3, @Value("${META_BUCKET}") String bucket) {
        this.s3 = s3;
        this.bucket = bucket;
    }

    public void upload(String key, String name) {
        s3.putObject(
            request -> request.bucket(bucket).key(key),
            RequestBody.fromString(name)
        );
    }

    public String getName(String key) {
        return s3.getObjectAsBytes(
            request -> request.bucket(bucket).key(key)
        ).asUtf8String();
    }

    public String getAlbumName(String albumId) {
        try {
            return getName("albums/" + albumId);
        } catch (S3Exception error) {
            if (error.statusCode() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Альбом не найден");
            }
            throw error;
        }
    }

    public void requirePhoto(String key) {
        try {
            s3.headObject(request -> request.bucket(bucket).key(key));
        } catch (S3Exception error) {
            if (error.statusCode() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Фотография не найдена");
            }
            throw error;
        }
    }

    public List<String> listKeys(String prefix) {
        ListObjectsV2Request request = ListObjectsV2Request.builder()
            .bucket(bucket)
            .prefix(prefix)
            .build();

        return s3.listObjectsV2Paginator(request)
            .contents()
            .stream()
            .map(S3Object::key)
            .toList();
    }

    public void delete(String key) {
        s3.deleteObject(request -> request.bucket(bucket).key(key));
    }
}
