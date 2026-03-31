package com.social.network.controller;

import com.social.network.application.service.UploadUseCase;
import com.social.network.presentation.dto.upload.UploadResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UploadControllerUnitTest {

    @Mock
        private UploadUseCase uploadApplicationService;

    @InjectMocks
        private com.social.network.presentation.controller.UploadController uploadController;

    @Test
        void shouldUploadImageAndReturnPublicUrl() throws Exception {
        MockMultipartFile multipartFile = new MockMultipartFile(
                "file",
                "avatar.png",
                "image/png",
                "avatar-image".getBytes()
        );

        when(uploadApplicationService.uploadImage(multipartFile, "profile"))
                .thenReturn(new UploadResponse(
                        "profile/2026/03/12/avatar.png",
                        "https://bucket.s3.us-east-1.amazonaws.com/profile/2026/03/12/avatar.png"
                ));

        UploadResponse response = uploadController.uploadImage(multipartFile, "profile");

        assertEquals("profile/2026/03/12/avatar.png", response.getKey());
        assertEquals("https://bucket.s3.us-east-1.amazonaws.com/profile/2026/03/12/avatar.png", response.getUrl());
    }

    @Test
    void shouldRejectEmptyImageUploads() {
        MockMultipartFile multipartFile = new MockMultipartFile(
                "file",
                "empty.png",
                "image/png",
                new byte[0]
        );

        when(uploadApplicationService.uploadImage(multipartFile, "chat"))
                .thenThrow(new RuntimeException("Image file is required"));

        RuntimeException exception = assertThrows(RuntimeException.class, () ->
                uploadController.uploadImage(multipartFile, "chat")
        );

        assertTrue(exception.getMessage().contains("Image file is required"));
                verify(uploadApplicationService).uploadImage(multipartFile, "chat");
    }
}