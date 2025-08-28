
package com.example.expiry.service;

import com.example.expiry.dto.FileInfo;
import com.example.expiry.dto.UploadResponse;
import com.example.expiry.entity.AuditLog;
import com.example.expiry.entity.FileObject;
import com.example.expiry.exception.NotFoundException;
import com.example.expiry.repository.AuditLogRepository;
import com.example.expiry.repository.FileObjectRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class FileService {

    private final FileObjectRepository fileRepo;
    private final AuditLogRepository auditRepo;

    private final Path storageRoot;
    private final Path trashDir;

    public FileService(
            FileObjectRepository fileRepo,
            AuditLogRepository auditRepo,
            @Value("${app.storage.dir:storage}") String storage,
            @Value("${app.storage.trash:.trash}") String trash) throws IOException {
        this.fileRepo = fileRepo;
        this.auditRepo = auditRepo;
        this.storageRoot = Paths.get(storage).toAbsolutePath();
        this.trashDir = storageRoot.resolve(trash);
        Files.createDirectories(this.storageRoot);
        Files.createDirectories(this.trashDir);
    }

    @Transactional
    public UploadResponse upload(MultipartFile file, Integer expiryMinutes, Instant expiryAt) throws IOException {
        if (file.isEmpty()) throw new IllegalArgumentException("Empty file");

        Instant now = Instant.now();
        Instant exp = expiryAt != null ? expiryAt :
                now.plus(expiryMinutes != null ? expiryMinutes : 5, ChronoUnit.MINUTES);

        String ext = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String stored = UUID.randomUUID().toString().replace("-", "");
        String storedName = ext != null ? stored + "." + ext : stored;

        Path target = storageRoot.resolve(storedName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        FileObject fo = FileObject.builder()
                .originalFilename(file.getOriginalFilename())
                .storedFilename(storedName)
                .contentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                .size(file.getSize())
                .relativePath(storageRoot.relativize(target).toString())
                .createdAt(now)
                .expiryAt(exp)
                .status(FileObject.Status.ACTIVE)
                .build();

        fo = fileRepo.save(fo);
        audit("UPLOAD", fo.getId(), "Uploaded " + fo.getOriginalFilename(), "USER");

        return new UploadResponse(
                fo.getId(),
                fo.getOriginalFilename(),
                fo.getContentType(),
                fo.getSize(),
                fo.getStatus().name(),
                "/api/files/" + fo.getId() + "/download",
                fo.getExpiryAt().toString()
        );
    }

    @Transactional(readOnly = true)
    public Resource loadForDownload(Long id) {
        FileObject fo = fileRepo.findById(id).orElseThrow(() -> new NotFoundException("File not found"));
        if (fo.getStatus() != FileObject.Status.ACTIVE) throw new NotFoundException("File not available");
        if (fo.getExpiryAt().isBefore(Instant.now())) throw new NotFoundException("File expired");

        Path path = storageRoot.resolve(fo.getRelativePath());
        if (!Files.exists(path)) throw new NotFoundException("File missing");
        audit("DOWNLOAD", fo.getId(), "Downloaded " + fo.getOriginalFilename(), "USER");
        return new FileSystemResource(path.toFile());
    }

    @Transactional(readOnly = true)
    public List<FileInfo> listActive() {
        return fileRepo.findAll().stream().map(fo ->
                new FileInfo(
                        fo.getId(),
                        fo.getOriginalFilename(),
                        fo.getStatus().name(),
                        fo.getSize(),
                        fo.getContentType(),
                        fo.getCreatedAt().toString(),
                        fo.getExpiryAt().toString()
                )
        ).collect(Collectors.toList());
    }

    @Transactional
    public void deleteManual(Long id) throws IOException {
        FileObject fo = fileRepo.findById(id).orElseThrow(() -> new NotFoundException("File not found"));
        Path path = storageRoot.resolve(fo.getRelativePath());
        moveToTrash(path);
        fo.setStatus(FileObject.Status.DELETED);
        fileRepo.save(fo);
        audit("DELETE", fo.getId(), "Manual delete", "ADMIN/USER");
    }

    @Transactional
    public int sweepExpired() throws IOException {
        List<FileObject> expired = fileRepo.findByStatusAndExpiryAtBefore(FileObject.Status.ACTIVE, Instant.now());
        int count = 0;
        for (FileObject fo : expired) {
            Path path = storageRoot.resolve(fo.getRelativePath());
            moveToTrash(path);
            fo.setStatus(FileObject.Status.DELETED);
            fileRepo.save(fo);
            audit("AUTO_DELETE", fo.getId(), "Auto-deleted on expiry", "SCHEDULER");
            count++;
        }
        // Mark remaining ACTIVE but past now as EXPIRED (if file missing)
        List<FileObject> toExpire = fileRepo.findByStatus(FileObject.Status.ACTIVE);
        for (FileObject fo : toExpire) {
            if (fo.getExpiryAt().isBefore(Instant.now())) {
                fo.setStatus(FileObject.Status.EXPIRED);
                fileRepo.save(fo);
                audit("EXPIRE_MARK", fo.getId(), "Marked expired", "SCHEDULER");
            }
        }
        return count;
    }

    private void moveToTrash(Path path) throws IOException {
        if (Files.exists(path)) {
            Path target = trashDir.resolve(path.getFileName().toString());
            Files.createDirectories(trashDir);
            Files.move(path, target, StandardCopyOption.REPLACE_EXISTING);
            // And remove permanently
            Files.deleteIfExists(target);
        }
    }

    private void audit(String action, Long fileId, String details, String actor) {
        AuditLog log = AuditLog.builder()
                .fileId(fileId)
                .action(action)
                .details(details)
                .timestamp(Instant.now())
                .actor(actor)
                .build();
        auditRepo.save(log);
    }
}
