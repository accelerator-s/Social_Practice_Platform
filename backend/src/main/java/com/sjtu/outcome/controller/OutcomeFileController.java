package com.sjtu.outcome.controller;

import com.sjtu.outcome.service.OutcomeFileAccessService;
import com.sjtu.outcome.service.OutcomeVersionService;
import java.util.List;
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

    private final OutcomeVersionService versions;

    public OutcomeFileController(OutcomeFileAccessService files, OutcomeVersionService versions) {
        this.versions = versions;
        this.files = files;
    }

    @GetMapping("/versions")
    public List<OutcomeVersionService.Entry> history(@AuthenticationPrincipal AuthenticatedUser user,
                                                      @PathVariable Long outcomeId) {
        return versions.history(user, outcomeId);
    }

    @GetMapping("/versions/{revision}")
    public OutcomeVersionService.Detail detail(@AuthenticationPrincipal AuthenticatedUser user,
                                               @PathVariable Long outcomeId, @PathVariable int revision) {
        return versions.detail(user, outcomeId, revision);
    }

    @GetMapping("/versions/{revision}/{part:resource|cover}")
    public ResponseEntity<Resource> versionFile(@AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long outcomeId, @PathVariable int revision, @PathVariable String part) {
        return response(versions.download(user, outcomeId, revision, "cover".equals(part)));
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
