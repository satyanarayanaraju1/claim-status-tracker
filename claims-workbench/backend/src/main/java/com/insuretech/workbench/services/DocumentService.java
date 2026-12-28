package com.insuretech.workbench.services;

import com.insuretech.workbench.data.ClaimEvent;
import com.insuretech.workbench.data.Document;
import com.insuretech.workbench.exceptions.NotFoundException;
import com.insuretech.workbench.exceptions.RuleViolationException;
import com.insuretech.workbench.repository.ClaimEventRepository;
import com.insuretech.workbench.repository.ClaimRepository;
import com.insuretech.workbench.repository.DocumentRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Files go to disk under a generated name; the row is inserted afterwards. */
@Service
public class DocumentService {
    public record Download(Document document, Path path) {
    }

    private final Path directory;
    private final ClaimRepository claims;
    private final ClaimEventRepository events;
    private final DocumentRepository documents;
    private final ClaimService claimService;
    private final TransactionTemplate transaction;

    DocumentService(@Value("${documents.directory}") Path directory, ClaimRepository claims,
                    ClaimEventRepository events, DocumentRepository documents, ClaimService claimService,
                    TransactionTemplate transaction) {
        this.directory = directory;
        this.claims = claims;
        this.events = events;
        this.documents = documents;
        this.claimService = claimService;
        this.transaction = transaction;
    }

    public void store(String claimId, String originalName, byte[] content, String actor) {
        claimService.requireAdjuster(actor);
        if (!claims.existsById(claimId)) {
            throw new NotFoundException("Claim");
        }
        String contentType = detectType(content);
        UUID id = UUID.randomUUID();
        Path file = directory.resolve(id.toString());
        try {
            Files.createDirectories(directory);
            Files.write(file, content);
            transaction.executeWithoutResult(status -> {
                documents.save(new Document(id, claimId, displayName(originalName), contentType, content.length,
                        id.toString(), actor));
                events.save(new ClaimEvent(claimId, "DOCUMENT_ADDED", displayName(originalName), actor));
            });
        } catch (IOException e) {
            delete(file);
            throw new UncheckedIOException(e);
        } catch (RuntimeException e) {
            delete(file);
            throw e;
        }
    }

    public Download find(String claimId, UUID documentId) {
        Document document = documents.findById(documentId)
                .filter(d -> d.getClaimId().equals(claimId))
                .orElseThrow(() -> new NotFoundException("Document"));
        Path path = directory.resolve(document.getStorageKey());
        if (!Files.exists(path)) {
            throw new NotFoundException("Document file");
        }
        return new Download(document, path);
    }

    /** Decided from the content, because the client's content type and file name can say anything. */
    private static String detectType(byte[] content) {
        if (startsWith(content, '%', 'P', 'D', 'F')) {
            return "application/pdf";
        }
        if (startsWith(content, 0x89, 'P', 'N', 'G')) {
            return "image/png";
        }
        if (startsWith(content, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        throw new RuleViolationException("Only PDF, JPEG and PNG files are accepted");
    }

    private static boolean startsWith(byte[] content, int... magic) {
        byte[] expected = new byte[magic.length];
        for (int i = 0; i < magic.length; i++) {
            expected[i] = (byte) magic[i];
        }
        return content.length >= magic.length && Arrays.equals(content, 0, magic.length, expected, 0, magic.length);
    }

    private static String displayName(String original) {
        String name = original == null ? "" : original.replaceAll("[\\p{Cntrl}/\\\\]", "_").strip();
        if (name.isEmpty()) {
            return "document";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // An unreferenced file is harmless; the original failure is what matters.
        }
    }
}
