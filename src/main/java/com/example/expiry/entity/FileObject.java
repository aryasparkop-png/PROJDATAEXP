
package com.example.expiry.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "file_objects")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FileObject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String originalFilename;

    @Column(nullable = false, unique = true)
    private String storedFilename;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private long size;

    @Column(nullable = false)
    private String relativePath; // e.g. "storage/abc123.bin"

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiryAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    public enum Status {
        ACTIVE, EXPIRED, DELETED
    }
}
