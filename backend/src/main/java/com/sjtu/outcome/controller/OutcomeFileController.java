package com.sjtu.outcome.controller;

import com.sjtu.outcome.service.OutcomeFileAccessService;
import com.sjtu.support.security.AuthenticatedUser;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/outcomes/{outcomeId}")
public class OutcomeFileController {

    private final OutcomeFileAccessService files;

    public OutcomeFileController(OutcomeFileAccessService files) {
        this.files = files;
    }

    @GetMapping("/resource")
    public ResponseEntity<Resource> resource(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long outcomeId
    ) {
        return response(files.resource(currentUser, outcomeId));
    }

    @GetMapping("/cover")
    public ResponseEntity<Resource> cover(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable Long outcomeId
    ) {
        return response(files.cover(currentUser, outcomeId));
    }

    private ResponseEntity<Resource> response(OutcomeFileAccessService.Download download) {
        ContentDisposition disposition = (download.attachment()
            ? ContentDisposition.attachment()
            : ContentDisposition.inline())
            .filename(download.fileName(), StandardCharsets.UTF_8)
            .build();
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(download.mediaType()))
            .contentLength(download.size())
            .cacheControl(CacheControl.noStore())
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .header("X-Content-Type-Options", "nosniff")
            .header("Content-Security-Policy", "default-src 'none'; frame-ancestors 'self'; sandbox")
            .header("Referrer-Policy", "no-referrer")
            .body(download.resource());
    }
}
