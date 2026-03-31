package com.social.network.presentation.controller;

import com.social.network.application.service.UploadUseCase;
import com.social.network.presentation.dto.upload.UploadResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private final UploadUseCase uploadApplicationService;

    public UploadController(UploadUseCase uploadApplicationService) {
        this.uploadApplicationService = uploadApplicationService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", required = false) String folder
    ) {
        return uploadApplicationService.uploadImage(file, folder);
    }
}
