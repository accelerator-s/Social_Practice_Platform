package com.sjtu.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import javax.imageio.ImageIO;

public final class MultipartTestBody {

    private MultipartTestBody() {
    }

    public static Body outcome(
        ObjectMapper mapper,
        Object metadata,
        FilePart resource,
        FilePart cover
    ) throws IOException {
        String boundary = "----sjtu-test-" + UUID.randomUUID();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeBoundary(output, boundary);
        write(output, "Content-Disposition: form-data; name=\"outcome\"\r\n");
        write(output, "Content-Type: application/json\r\n\r\n");
        output.write(mapper.writeValueAsBytes(metadata));
        write(output, "\r\n");
        writePart(output, boundary, "resource", resource);
        writePart(output, boundary, "cover", cover);
        write(output, "--" + boundary + "--\r\n");
        return new Body(
            "multipart/form-data; boundary=" + boundary,
            HttpRequest.BodyPublishers.ofByteArray(output.toByteArray())
        );
    }

    public static Body outcomeBatch(ObjectMapper mapper, Object metadata, java.util.List<FilePart> resources) throws IOException {
        String boundary = "----sjtu-test-" + UUID.randomUUID();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeBoundary(output, boundary);
        write(output, "Content-Disposition: form-data; name=\"outcome\"\r\nContent-Type: application/json\r\n\r\n");
        output.write(mapper.writeValueAsBytes(metadata));
        write(output, "\r\n");
        for (FilePart part : resources) writePart(output, boundary, "resources", part);
        write(output, "--" + boundary + "--\r\n");
        return new Body("multipart/form-data; boundary=" + boundary, HttpRequest.BodyPublishers.ofByteArray(output.toByteArray()));
    }

    public static FilePart image(String name) throws IOException {
        return image(name, name.hashCode());
    }

    public static FilePart image(String name, int color) throws IOException {
        BufferedImage image = new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, color);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return new FilePart(name, "image/png", output.toByteArray());
    }

    public static FilePart pdf(String name) {
        try (var document = new org.apache.pdfbox.pdmodel.PDDocument();
             var output = new ByteArrayOutputStream()) {
            document.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            document.save(output);
            return new FilePart(name, "application/pdf", output.toByteArray());
        } catch (IOException exception) { throw new IllegalStateException(exception); }
    }

    public static FilePart mp4(String name) {
        byte[] bytes = Base64.getDecoder().decode("AAAAGGZ0eXBtcDQyAAAAAG1wNDJpc29t");
        return new FilePart(name, "video/mp4", bytes);
    }

    public static FilePart textAsImage(String name) {
        return new FilePart(name, "image/png", "not an image".getBytes(StandardCharsets.UTF_8));
    }

    private static void writePart(
        ByteArrayOutputStream output,
        String boundary,
        String field,
        FilePart part
    ) throws IOException {
        if (part == null) return;
        writeBoundary(output, boundary);
        write(output, "Content-Disposition: form-data; name=\"" + field
            + "\"; filename=\"" + part.fileName() + "\"\r\n");
        write(output, "Content-Type: " + part.mediaType() + "\r\n\r\n");
        output.write(part.bytes());
        write(output, "\r\n");
    }

    private static void writeBoundary(ByteArrayOutputStream output, String boundary) throws IOException {
        write(output, "--" + boundary + "\r\n");
    }

    private static void write(ByteArrayOutputStream output, String value) throws IOException {
        output.write(value.getBytes(StandardCharsets.UTF_8));
    }

    public record Body(String contentType, HttpRequest.BodyPublisher publisher) {
    }

    public record FilePart(String fileName, String mediaType, byte[] bytes) {
    }
}
