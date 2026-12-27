package com.claimwise.document.service;

import com.claimwise.document.domain.ExtractionMethod;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class DocumentTextExtractionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentTextExtractionService.class);
    private static final int MAX_OCR_PDF_PAGES = 5;

    private final TesseractOcrService ocrService;

    public DocumentTextExtractionService(TesseractOcrService ocrService) {
        this.ocrService = ocrService;
    }

    public ExtractionResult extract(byte[] content, String contentType) {
        if ("application/pdf".equals(contentType)) {
            return extractFromPdf(content);
        }
        if ("image/jpeg".equals(contentType) || "image/png".equals(contentType)) {
            String suffix = "image/png".equals(contentType) ? ".png" : ".jpg";
            TesseractOcrService.OcrOutcome outcome = ocrService.extractTextFromBytes(content, suffix);
            if (!outcome.success()) {
                return ExtractionResult.failed(ExtractionMethod.TESSERACT_OCR, outcome.error(), 1);
            }
            return ExtractionResult.completed(ExtractionMethod.TESSERACT_OCR, outcome.text(), 1);
        }
        return ExtractionResult.failed(ExtractionMethod.NONE, "Unsupported file type for text extraction.", null);
    }

    private ExtractionResult extractFromPdf(byte[] content) {
        try (PDDocument document = Loader.loadPDF(content)) {
            int pages = document.getNumberOfPages();
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            String cleaned = text == null ? "" : text.trim();
            if (StringUtils.hasText(cleaned)) {
                return ExtractionResult.completed(ExtractionMethod.PDFBOX, cleaned, pages);
            }

            // Likely a scanned PDF with no embedded text layer — fall back to Tesseract OCR.
            if (!ocrService.isAvailable()) {
                return ExtractionResult.failed(
                        ExtractionMethod.TESSERACT_OCR,
                        "Scanned PDF detected (no embedded text), and Tesseract OCR is not installed on this server.",
                        pages
                );
            }
            return ocrPdfPages(document, pages);
        } catch (IOException ex) {
            log.warn("PDFBox could not read uploaded PDF: {}", ex.getMessage());
            return ExtractionResult.failed(
                    ExtractionMethod.PDFBOX,
                    "The PDF file could not be read. It may be encrypted, corrupted, or malformed.",
                    null
            );
        }
    }

    private ExtractionResult ocrPdfPages(PDDocument document, int totalPages) {
        PDFRenderer renderer = new PDFRenderer(document);
        int pagesToScan = Math.min(totalPages, MAX_OCR_PDF_PAGES);
        StringBuilder builder = new StringBuilder();
        for (int pageIndex = 0; pageIndex < pagesToScan; pageIndex++) {
            try {
                BufferedImage image = renderer.renderImageWithDPI(pageIndex, 200);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(image, "png", baos);
                TesseractOcrService.OcrOutcome outcome = ocrService.extractTextFromBytes(baos.toByteArray(), ".png");
                if (!outcome.success()) {
                    return ExtractionResult.failed(ExtractionMethod.TESSERACT_OCR, outcome.error(), totalPages);
                }
                if (StringUtils.hasText(outcome.text())) {
                    if (builder.length() > 0) {
                        builder.append("\n\n--- Page ").append(pageIndex + 1).append(" ---\n");
                    }
                    builder.append(outcome.text());
                }
            } catch (IOException ex) {
                log.warn("Failed rendering PDF page {} for OCR: {}", pageIndex + 1, ex.getMessage());
                return ExtractionResult.failed(ExtractionMethod.TESSERACT_OCR, "Failed to render scanned PDF page for OCR.", totalPages);
            }
        }
        return ExtractionResult.completed(ExtractionMethod.TESSERACT_OCR, builder.toString().trim(), totalPages);
    }
}
