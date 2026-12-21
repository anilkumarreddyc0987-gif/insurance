package com.insurance.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.insurance.application.config.UploadProperties;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.service.impl.DocumentStorage;

class DocumentStorageTest {

    @TempDir
    Path dir;

    private DocumentStorage storage() {
        return new DocumentStorage(new UploadProperties(dir.toString(), 1024));
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    @DisplayName("A genuine PDF is stored under a random name")
    void storesPdf() {
        var file = new MockMultipartFile("file", "../../evil name.pdf", "application/pdf", ascii("%PDF-1.4 hello"));
        var stored = storage().store(file);
        assertThat(stored.storedName()).endsWith(".pdf").doesNotContain("evil");
        assertThat(stored.originalName()).doesNotContain("..").doesNotContain("/");
        assertThat(Files.exists(dir.resolve(stored.storedName()))).isTrue();
    }

    @Test
    @DisplayName("Executables and unknown types are rejected")
    void rejectsWrongExtension() {
        var file = new MockMultipartFile("file", "run.exe", "application/octet-stream", ascii("MZ...."));
        assertThatThrownBy(() -> storage().store(file)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("A file whose content does not match its extension is rejected")
    void rejectsFakeImage() {
        var file = new MockMultipartFile("file", "photo.png", "image/png", ascii("this is text"));
        assertThatThrownBy(() -> storage().store(file)).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    @DisplayName("Oversized and empty files are rejected")
    void rejectsSize() {
        var big = new MockMultipartFile("file", "big.pdf", "application/pdf", ascii("%PDF" + "x".repeat(2000)));
        var empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThatThrownBy(() -> storage().store(big)).isInstanceOf(BusinessRuleException.class).hasMessageContaining("too large");
        assertThatThrownBy(() -> storage().store(empty)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Path traversal in a stored name is blocked")
    void blocksTraversal() {
        assertThatThrownBy(() -> storage().resolve("../secret.txt")).isInstanceOf(BusinessRuleException.class);
    }
}
