package com.example.aichat.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@Service
public class PdfService {

    private final VectorStore vectorStore;

    public PdfService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    // Step 1: Read PDF with exception handling
    public List<Document> readPdf(MultipartFile file) {

        try {

            PagePdfDocumentReader reader =
                    new PagePdfDocumentReader(file.getResource());

            return reader.get();

        } catch (RuntimeException e) {

            Throwable cause = e;

            while (cause != null) {

                if (cause instanceof IOException) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Unable to read PDF. Please upload a valid, unlocked PDF.",
                            e
                    );
                }

                cause = cause.getCause();
            }

            throw e;
        }
    }

    // Step 2: Split documents into chunks
    public List<Document> splitDocuments(List<Document> documents) {

        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(500)
                .build();

        List<Document> chunks = splitter.split(documents);

        return chunks;
    }

    // Step 3: Generate embeddings and store them
    public void storeDocuments(List<Document> chunks) {

        vectorStore.add(chunks);
    }

    // Step 4: Perform similarity search
    public List<Document> searchDocuments(String question) {

        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(3)
                .similarityThreshold(0.50)
                .build();

        List<Document> results =
                vectorStore.similaritySearch(request);

        return results;
    }
}