package com.sagar.resumeanalyzer;

import java.io.IOException;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/resume")
public class ResumeController {
    static final int MAX_CHARS = 40000;
    public record Input(String resumeText, String jobDescription) {}
    private final AnalysisService service;
    public ResumeController(AnalysisService service) {
        this.service = service;
    }

    @PostMapping("/analyze")
    public AnalysisService.Report analyze(@RequestBody Input input) {
        checkText(input.resumeText(), "Resume");
        checkText(input.jobDescription(), "Job description");
        return service.analyze(input.resumeText(), input.jobDescription());
    }

    private static void checkText(String text, String label) {
        if (text == null || text.isBlank()) throw invalid(label + " text is required.");
        if (text.length() > MAX_CHARS) throw invalid(label + " must be 40,000 characters or fewer.");
    }

    @PostMapping("/extract")
    public Map<String, String> extract(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw invalid("The file is empty.");
        if (file.getSize() > 2 * 1024 * 1024) throw invalid("Choose a PDF under 2 MB.");
        try (var pdf = Loader.loadPDF(file.getBytes())) {
            if (!pdf.getCurrentAccessPermission().canExtractContent()) throw invalid("This PDF restricts text extraction.");
            if (pdf.getNumberOfPages() > 20) throw invalid("Choose a PDF with 20 pages or fewer.");
            String text = new PDFTextStripper().getText(pdf).strip();
            if (text.isBlank()) throw invalid("This PDF has no readable text. Paste the resume text instead.");
            checkText(text, "Extracted resume");
            return Map.of("text", text);
        } catch (InvalidPasswordException error) {
            throw invalid("Choose an unlocked PDF.");
        } catch (IOException error) {
            throw invalid("This PDF could not be read. Try another file or paste the text.");
        }
    }

    private static ResponseStatusException invalid(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    @ExceptionHandler(ResponseStatusException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String, String> invalidRequest(ResponseStatusException error) {
        return Map.of("message", error.getReason());
    }
}

@RestControllerAdvice
class UploadErrors {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    Map<String, String> tooLarge() {
        return Map.of("message", "Choose a PDF under 2 MB.");
    }
}
