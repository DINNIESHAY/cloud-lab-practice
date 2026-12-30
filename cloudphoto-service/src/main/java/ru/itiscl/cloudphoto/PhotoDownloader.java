package ru.itiscl.cloudphoto;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PhotoDownloader {

    public byte[] downloadJpeg(String url) {
        URI uri = parseUrl(url);

        try {
            HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();

            connection.setConnectTimeout(5_000);
            connection.setReadTimeout(15_000);
            connection.setInstanceFollowRedirects(false);

            try {
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Не удалось скачать фотографию");
                }

                String contentType = connection.getHeaderField("Content-Type");
                String mediaType = contentType == null ? "" : contentType.split(";", 2)[0].trim();

                if (!"image/jpeg".equalsIgnoreCase(mediaType)) {
                    throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Ожидается изображение JPEG");
                }

                try (InputStream input = connection.getInputStream()) {
                    return input.readAllBytes();
                }
            } finally {
                connection.disconnect();
            }
        } catch (IOException error) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Не удалось скачать фотографию");
        }
    }

    private URI parseUrl(String url) {
        URI uri = URI.create(url);
        boolean supportedScheme = "https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme());

        if (!supportedScheme || uri.getHost() == null || uri.getUserInfo() != null || uri.getPort() > 65535) {
            throw new IllegalArgumentException("Некорректный URL");
        }

        return uri;
    }
}

