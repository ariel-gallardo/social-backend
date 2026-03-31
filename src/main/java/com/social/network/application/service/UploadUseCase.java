package com.social.network.application.service;

import com.social.network.presentation.dto.upload.UploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface UploadUseCase {
    UploadResponse uploadImage(MultipartFile file, String folder);
}
