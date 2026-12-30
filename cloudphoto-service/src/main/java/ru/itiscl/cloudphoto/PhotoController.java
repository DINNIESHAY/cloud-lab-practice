package ru.itiscl.cloudphoto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.f4b6a3.uuid.UuidCreator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/albums/{id}")
public class PhotoController {

    private final MetadataStorage metadataStorage;
    private final PhotoStorage photoStorage;
    private final PhotoDownloader downloader;
    private final String publicBase;

    public PhotoController(
            MetadataStorage metadataStorage,
            PhotoStorage photoStorage,
            PhotoDownloader downloader,
            @Value("${PUBLIC_BASE}") String publicBase) {
        this.metadataStorage = metadataStorage;
        this.photoStorage = photoStorage;
        this.downloader = downloader;
        this.publicBase = publicBase;
    }

    public record Photo(String id, String name, String link) {}

    public record AlbumPhotos(String id, String name, List<Photo> photos) {}

    @PostMapping("/photos")
    @ResponseStatus(HttpStatus.CREATED)
    public Photo addPhoto(@PathVariable("id") String albumId, @RequestBody JsonNode body) {
        metadataStorage.getAlbumName(albumId);

        if (!body.path("photo").isTextual() || !body.path("url").isTextual()) {
            throw new IllegalArgumentException("Поля photo и url обязательны и должны быть строками");
        }

        String photoName = body.path("photo").asText();
        byte[] image = downloader.downloadJpeg(body.path("url").asText());
        String photoId = UuidCreator.getTimeOrderedEpoch().toString();

        photoStorage.upload(photoId, image);
        metadataStorage.upload("photos/" + albumId + "/" + photoId, photoName);

        return photoWithLink(photoId, photoName);
    }

    @GetMapping("/photos")
    public AlbumPhotos listPhotos(@PathVariable("id") String albumId) {
        String albumName = metadataStorage.getAlbumName(albumId);
        String prefix = "photos/" + albumId + "/";
        List<Photo> photos = new ArrayList<>();

        for (String key : metadataStorage.listKeys(prefix)) {
            String photoId = key.substring(prefix.length());
            String photoName = metadataStorage.getName(key);
            photos.add(photoWithLink(photoId, photoName));
        }

        photos.sort(Comparator.comparing(Photo::name));
        return new AlbumPhotos(albumId, albumName, photos);
    }

    @DeleteMapping("/photos/{photo_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePhoto(@PathVariable("id") String albumId, @PathVariable("photo_id") String photoId) {
        metadataStorage.getAlbumName(albumId);

        String metaKey = "photos/" + albumId + "/" + photoId;
        metadataStorage.requirePhoto(metaKey);
        deletePhotoObjects(metaKey, photoId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAlbum(@PathVariable("id") String albumId) {
        metadataStorage.getAlbumName(albumId);

        String prefix = "photos/" + albumId + "/";

        for (String metaKey : metadataStorage.listKeys(prefix)) {
            String photoId = metaKey.substring(prefix.length());
            deletePhotoObjects(metaKey, photoId);
        }

        metadataStorage.delete("albums/" + albumId);
    }

    private Photo photoWithLink(String id, String name) {
        return new Photo(id, name, publicBase + "/photos/" + id);
    }

    private void deletePhotoObjects(String metaKey, String photoId) {
        photoStorage.delete(photoId);
        metadataStorage.delete(metaKey);
    }
}
