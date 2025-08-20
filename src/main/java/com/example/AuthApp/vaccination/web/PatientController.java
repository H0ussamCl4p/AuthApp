package com.example.AuthApp.vaccination.web;

import com.example.AuthApp.vaccination.dto.*;
import com.example.AuthApp.vaccination.service.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController {
    private final PatientService svc;

    @PostMapping
    public PatientResponse create(@Validated @RequestBody PatientCreateRequest rq) {
        return svc.create(rq);
    }

    @GetMapping
    public Page<PatientResponse> list(@RequestParam(required=false) String q,
                                      @PageableDefault(size=20, sort="lastName") Pageable pageable) {
        return svc.search(q, pageable);
    }

    @PostMapping("/{id}/assign")
    public VaccinationResponse assign(@PathVariable Long id,
                                      @Validated @RequestBody VaccinationAssignRequest rq) {
        return svc.assign(id, rq);
    }

    @GetMapping("/{id}/vaccinations")
    public List<VaccinationResponse> vaccinations(@PathVariable Long id) {
        return svc.vaccinationsForPatient(id);
    }

    @GetMapping("/{id}")
    public PatientResponse get(@PathVariable Long id) {
        return svc.get(id);
    }

    @PutMapping("/{id}")
    public PatientResponse update(@PathVariable Long id,
                                  @Validated @RequestBody PatientUpdateRequest rq) {
        return svc.update(id, rq);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        svc.delete(id);
    }

}
