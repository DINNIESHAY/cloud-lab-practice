package ru.itiscl.cloudphoto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.f4b6a3.uuid.UuidCreator;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/albums")
public class AlbumController {

    private final MetadataStorage metadataStorage;

    public AlbumController(MetadataStorage metadataStorage) {
        this.metadataStorage = metadataStorage;
    }

    public record Album(String id, String name) {}

    public record AlbumList(List<Album> albums) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Album createAlbum(@RequestBody JsonNode body) {
        JsonNode name = body.path("name");

        if (!name.isTextual()) {
            throw new IllegalArgumentException("Поле name обязательно и должно быть строкой");
        }

        String albumId = UuidCreator.getTimeOrderedEpoch().toString();
        String albumName = name.asText();

        metadataStorage.upload("albums/" + albumId, albumName);

        return new Album(albumId, albumName);
    }

    @GetMapping
    public AlbumList listAlbums() {
        String prefix = "albums/";
        List<Album> albums = new ArrayList<>();

        for (String key : metadataStorage.listKeys(prefix)) {
            String albumId = key.substring(prefix.length());
            String albumName = metadataStorage.getName(key);
            albums.add(new Album(albumId, albumName));
        }

        albums.sort(Comparator.comparing(Album::name));
        return new AlbumList(albums);
    }
}
