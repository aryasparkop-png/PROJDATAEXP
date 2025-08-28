
package com.example.expiry.dto;

public record FileInfo(Long id, String name, String status, long size, String contentType, String createdAt, String expiryAt) {}
