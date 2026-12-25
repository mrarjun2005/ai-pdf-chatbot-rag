package com.example.aichat.controller;

import com.example.aichat.service.PdfService;
import org.springframework.ai.document.Document;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class PdfController {

    private final PdfService pdfService;

    public PdfController(PdfService pdfService) {
        this.pdfService = pdfService;
    }

    @PostMapping("/upload")
    public String uploadPdf(@RequestParam("file") MultipartFile file) {

        // Empty file validation
        if (file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please upload a non-empty PDF file."
            );
        }

        // File type validation
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF files are allowed."
            );
        }

        // Extract text
        List<Document> documents = pdfService.readPdf(file);

        // Check whether readable text exists
        boolean hasText = false;

        for (Document document : documents) {

            String text = document.getText();

            if (text != null && !text.isBlank()) {
                hasText = true;
                break;
            }
        }

        if (!hasText) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "PDF contains no readable text."
            );
        }

        // Perform chunking
        List<Document> chunks = pdfService.splitDocuments(documents);

        if (chunks.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No usable text chunks were generated."
            );
        }

        // Store embeddings
        pdfService.storeDocuments(chunks);

        return "PDF processed successfully. Total chunks stored: "
                + chunks.size();
    }

    @PostMapping("/search")
    public String searchPdf(@RequestBody String question) {

        List<Document> results =
                pdfService.searchDocuments(question);

        StringBuilder response = new StringBuilder();

        for (Document document : results) {

            response.append("Similarity Score: ")
                    .append(document.getScore())
                    .append("\n");

            response.append(document.getText())
                    .append("\n\n");
        }

        return response.toString();
    }
}