
package com.example.expiry.repository;

import com.example.expiry.entity.FileObject;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileObjectRepository extends JpaRepository<FileObject, Long> {
    List<FileObject> findByStatus(FileObject.Status status);
    List<FileObject> findByStatusAndExpiryAtBefore(FileObject.Status status, Instant before);
}
