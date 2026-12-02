package com.donornexa.common;

import com.donornexa.common.service.FileUploadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("File Upload Service Security & Magic Byte Validation Tests")
class FileUploadServiceTest {

    private FileUploadService fileUploadService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        fileUploadService = new FileUploadService();
        ReflectionTestUtils.setField(fileUploadService, "uploadBaseDir", tempDir.toString());
        fileUploadService.init();
    }

    @Test
    @DisplayName("Successfully saves genuine JPG with FF D8 FF binary magic header")
    void testSaveValidJpg() throws IOException {
        byte[] jpgBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46};
        MockMultipartFile file = new MockMultipartFile("photo", "avatar.jpg", "image/jpeg", jpgBytes);

        String savedFilename = fileUploadService.saveDonorPhoto(file);
        assertThat(savedFilename).endsWith(".jpg");
        assertThat(fileUploadService.getPhotoResource(savedFilename)).isNotNull();
    }

    @Test
    @DisplayName("Successfully saves genuine PNG with 89 50 4E 47 binary magic header")
    void testSaveValidPng() throws IOException {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile("photo", "avatar.png", "image/png", pngBytes);

        String savedFilename = fileUploadService.saveDonorPhoto(file);
        assertThat(savedFilename).endsWith(".png");
        assertThat(fileUploadService.getPhotoResource(savedFilename)).isNotNull();
    }

    @Test
    @DisplayName("Successfully saves genuine PDF with %PDF- binary magic header")
    void testSaveValidPdf() throws IOException {
        byte[] pdfBytes = "%PDF-1.7 sample document binary payload".getBytes();
        MockMultipartFile file = new MockMultipartFile("licenceFile", "licence.pdf", "application/pdf", pdfBytes);

        String savedFilename = fileUploadService.saveHospitalLicence(file);
        assertThat(savedFilename).startsWith("licence_").endsWith(".pdf");
        assertThat(fileUploadService.getLicenceResource(savedFilename)).isNotNull();
    }

    @Test
    @DisplayName("Rejects spoofed JPG file with invalid binary header")
    void testRejectSpoofedJpg() {
        byte[] textBytes = "MZ Windows Executable binary content".getBytes();
        MockMultipartFile file = new MockMultipartFile("photo", "malicious.jpg", "image/jpeg", textBytes);

        assertThatThrownBy(() -> fileUploadService.saveDonorPhoto(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("binary signatures");
    }

    @Test
    @DisplayName("Rejects non-whitelisted file extension")
    void testRejectInvalidExtension() {
        byte[] payload = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
        MockMultipartFile file = new MockMultipartFile("photo", "script.exe", "application/octet-stream", payload);

        assertThatThrownBy(() -> fileUploadService.saveDonorPhoto(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only JPG and PNG images are allowed");
    }

    @Test
    @DisplayName("Rejects donor photo exceeding 2MB maximum quota")
    void testRejectOversizedPhoto() {
        byte[] largeBytes = new byte[(int) (FileUploadService.MAX_PHOTO_SIZE + 1024)];
        largeBytes[0] = (byte) 0xFF;
        largeBytes[1] = (byte) 0xD8;
        largeBytes[2] = (byte) 0xFF;
        MockMultipartFile file = new MockMultipartFile("photo", "big.jpg", "image/jpeg", largeBytes);

        assertThatThrownBy(() -> fileUploadService.saveDonorPhoto(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds maximum limit of 2MB");
    }

    @Test
    @DisplayName("Rejects hospital licence exceeding 5MB maximum quota")
    void testRejectOversizedPdf() {
        byte[] largeBytes = new byte[(int) (FileUploadService.MAX_LICENCE_SIZE + 1024)];
        byte[] pdfMagic = "%PDF-".getBytes();
        System.arraycopy(pdfMagic, 0, largeBytes, 0, pdfMagic.length);
        MockMultipartFile file = new MockMultipartFile("licenceFile", "big.pdf", "application/pdf", largeBytes);

        assertThatThrownBy(() -> fileUploadService.saveHospitalLicence(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds maximum limit of 5MB");
    }
}
