
package com.example.expiry.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "audit_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long fileId;

    @Column(nullable = false)
    private String action; // UPLOAD, DOWNLOAD, DELETE, AUTO_DELETE, EXPIRE_MARK

    @Column(length = 1000)
    private String details;

    @Column(nullable = false)
    private Instant timestamp;

    private String actor; // USER or ADMIN or SCHEDULER
}
