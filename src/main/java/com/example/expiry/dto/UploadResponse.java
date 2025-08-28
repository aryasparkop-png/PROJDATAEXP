
package com.example.expiry.dto;

public record UploadResponse(Long id, String originalFilename, String contentType, long size, String status, String downloadUrl, String expiryAt) {}
