package com.example.AuthApp.vaccination.service;

import com.example.AuthApp.vaccination.model.Patient;
import com.example.AuthApp.vaccination.model.Vaccination;
import com.example.AuthApp.vaccination.model.VaccinationStatus;
import com.example.AuthApp.vaccination.repo.PatientRepository;
import com.example.AuthApp.vaccination.repo.VaccinationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PdfService {
    private final SpringTemplateEngine thymeleaf;
    private final PatientRepository patientRepo;
    private final VaccinationRepository vaccRepo;

    public byte[] patientReport(Long patientId) {
        Patient p = patientRepo.findById(patientId).orElseThrow();
        List<Vaccination> vs = vaccRepo.findByPatientIdOrderByDoseNumber(patientId);

        int age = (p.getDateOfBirth() != null)
                ? Period.between(p.getDateOfBirth(), LocalDate.now()).getYears()
                : 0;

        // ---- stats for the dashboard cards ----
        long done      = vs.stream().filter(v -> v.getStatus() == VaccinationStatus.DONE).count();
        long scheduled = vs.stream().filter(v -> v.getStatus() == VaccinationStatus.SCHEDULED).count();
        long cancelled = vs.stream().filter(v -> v.getStatus() == VaccinationStatus.CANCELLED).count();
        long noShow    = vs.stream().filter(v -> v.getStatus() == VaccinationStatus.NO_SHOW).count();

        // ---- template context ----
        Context ctx = new Context();
        ctx.setVariable("p", p);
        ctx.setVariable("vaccinations", vs);
        ctx.setVariable("age", age);
        ctx.setVariable("now", LocalDateTime.now());
        ctx.setVariable("stats_total", vs.size());
        ctx.setVariable("stats_done", done);
        ctx.setVariable("stats_scheduled", scheduled);
        ctx.setVariable("stats_other", cancelled + noShow);

        String html = thymeleaf.process("patient-report", ctx);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();

            // Resolve <link rel="stylesheet" href="patient-report.css"> and assets/logo.png
            ClassPathResource base = new ClassPathResource("templates/");
            builder.withHtmlContent(html, base.getURL().toExternalForm());

            // Fonts (only if present). Names must match CSS font-family.
            registerFont(builder, "fonts/Poppins-Regular.ttf", "Poppins");                 // primary
            registerFont(builder, "fonts/NotoNaskhArabic-Regular.ttf", "Noto Naskh Arabic"); // Arabic fallback (optional)
            registerFont(builder, "fonts/DejaVuSans.ttf", "DejaVu Sans");                  // last-resort fallback (optional)

            builder.useFastMode();
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF", e);
        }
    }

    /** Register a classpath TTF font, wrapping IO as unchecked for the Supplier. */
    private static void registerFont(PdfRendererBuilder builder, String classpath, String familyName) {
        try {
            ClassPathResource res = new ClassPathResource(classpath);
            if (!res.exists()) return;
            builder.useFont(() -> {
                try { return res.getInputStream(); }
                catch (IOException io) { throw new UncheckedIOException(io); }
            }, familyName);
        } catch (Exception ignore) {
            // If a font is missing it's fine; renderer will use the next fallback.
        }
    }
}
