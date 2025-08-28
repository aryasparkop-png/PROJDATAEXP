
package com.example.expiry.controller;

import com.example.expiry.dto.FileInfo;
import com.example.expiry.dto.UploadResponse;
import com.example.expiry.service.FileService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse upload(@RequestPart("file") MultipartFile file,
                                 @RequestParam(value = "expiryMinutes", required = false) Integer expiryMinutes,
                                 @RequestParam(value = "expiryAt", required = false) String expiryAtIso) throws IOException {
        Instant expiryAt = expiryAtIso != null && !expiryAtIso.isBlank() ? Instant.parse(expiryAtIso) : null;
        return fileService.upload(file, expiryMinutes, expiryAt);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id, HttpServletRequest request) {
        Resource resource = fileService.loadForDownload(id);
        String contentType = request.getServletContext().getMimeType(resource.getFilename());
        if (contentType == null) contentType = "application/octet-stream";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename="" + resource.getFilename() + """)
                .body(resource);
    }

    @GetMapping
    public List<FileInfo> list() {
        return fileService.listActive();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) throws IOException {
        fileService.deleteManual(id);
        return ResponseEntity.noContent().build();
    }
}
