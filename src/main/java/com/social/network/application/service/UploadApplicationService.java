package com.social.network.application.service;

import com.social.network.presentation.dto.upload.UploadResponse;
import com.social.network.services.storage.S3StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class UploadApplicationService implements UploadUseCase {

    private final S3StorageService s3StorageService;

    public UploadResponse uploadImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Image file is required");
        }

        try {
            S3StorageService.UploadedFile uploaded = s3StorageService.uploadImage(
                    folder,
                    file.getOriginalFilename(),
                    file.getContentType(),
                    file.getBytes()
            );
            return new UploadResponse(uploaded.key(), uploaded.url());
        } catch (IOException exception) {
            throw new RuntimeException("Failed to read image file");
        }
    }
}