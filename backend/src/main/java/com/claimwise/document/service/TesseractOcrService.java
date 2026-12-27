package com.claimwise.document.service;

import com.claimwise.document.config.DocumentProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TesseractOcrService {

    private static final Logger log = LoggerFactory.getLogger(TesseractOcrService.class);

    private final DocumentProperties properties;

    public TesseractOcrService(DocumentProperties properties) {
        this.properties = properties;
    }

    public boolean isAvailable() {
        if (!properties.tesseractEnabled()) {
            return false;
        }
        try {
            Process process = new ProcessBuilder(properties.tesseractCommand(), "--version")
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            return process.exitValue() == 0;
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return false;
        }
    }

    public OcrOutcome extractText(Path imagePath) {
        if (!properties.tesseractEnabled()) {
            return OcrOutcome.failure("OCR is disabled in server configuration.");
        }
        ProcessBuilder builder = new ProcessBuilder(
                properties.tesseractCommand(),
                imagePath.toAbsolutePath().toString(),
                "stdout",
                "-l",
                properties.tesseractLanguage()
        );
        builder.redirectErrorStream(true);
        try {
            Process process = builder.start();
            boolean finished = process.waitFor(properties.tesseractTimeoutSeconds(), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return OcrOutcome.failure("OCR timed out after " + properties.tesseractTimeoutSeconds() + " seconds.");
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0) {
                log.warn("Tesseract exited with code {} for {}: {}", process.exitValue(), imagePath.getFileName(), output);
                return OcrOutcome.failure("OCR failed to read text from this image.");
            }
            return OcrOutcome.success(output);
        } catch (IOException ex) {
            return OcrOutcome.failure("Tesseract OCR is not installed on this server. Install tesseract-ocr and retry processing.");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return OcrOutcome.failure("OCR processing was interrupted.");
        }
    }

    public OcrOutcome extractTextFromBytes(byte[] imageBytes, String suffix) {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("claimwise-ocr-", suffix);
            Files.write(tempFile, imageBytes);
            return extractText(tempFile);
        } catch (IOException ex) {
            return OcrOutcome.failure("Could not prepare image for OCR processing.");
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                }
            }
        }
    }

    public record OcrOutcome(boolean success, String text, String error) {
        public static OcrOutcome success(String text) {
            return new OcrOutcome(true, text, null);
        }

        public static OcrOutcome failure(String error) {
            return new OcrOutcome(false, null, error);
        }
    }
}
