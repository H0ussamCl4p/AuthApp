package com.example.AuthApp.vaccination.web;

import com.example.AuthApp.vaccination.dto.*;
import com.example.AuthApp.vaccination.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vaccinations")
@RequiredArgsConstructor
public class VaccinationController {
    private final PatientService svc;

    @PatchMapping("/{vaccinationId}/status")
    public VaccinationResponse updateStatus(@PathVariable Long vaccinationId,
                                            @Validated @RequestBody VaccinationUpdateStatusRequest rq) {
        return svc.updateStatus(vaccinationId, rq);
    }
}
