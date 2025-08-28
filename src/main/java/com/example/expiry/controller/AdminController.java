
package com.example.expiry.controller;

import com.example.expiry.entity.AuditLog;
import com.example.expiry.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AuditLogRepository auditRepo;

    @Value("${app.admin.apiKey:}")
    private String apiKey;

    private void checkKey(String provided) {
        if (apiKey == null || apiKey.isBlank()) return; // disabled
        if (!apiKey.equals(provided)) {
            throw new RuntimeException("Unauthorized: invalid API key");
        }
    }

    @GetMapping("/audit")
    public List<AuditLog> audit(@RequestHeader(value = "X-API-KEY", required = false) String key) {
        checkKey(key);
        return auditRepo.findAll();
    }

    @PostMapping("/sweep")
    public ResponseEntity<?> sweepNow(@RequestHeader(value = "X-API-KEY", required = false) String key) {
        checkKey(key);
        return ResponseEntity.ok().build();
    }
}
