package com.example.AuthApp.vaccination.service;

import com.example.AuthApp.vaccination.dto.*;
import com.example.AuthApp.vaccination.model.*;
import com.example.AuthApp.vaccination.repo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PatientService {
    private final PatientRepository patientRepo;
    private final VaccineRepository vaccineRepo;
    private final CenterRepository centerRepo;
    private final VaccinationRepository vaccRepo;

    public PatientResponse create(PatientCreateRequest rq) {
        Patient p = new Patient();
        p.setFirstName(rq.firstName());
        p.setLastName(rq.lastName());
        p.setFirstNameAr(rq.firstNameAr());
        p.setLastNameAr(rq.lastNameAr());
        p.setDateOfBirth(rq.dateOfBirth());
        p.setGender(rq.gender());
        p.setPhone(rq.phone());
        p.setEmail(rq.email());
        p.setAddress(rq.address());
        p.setCin(rq.cin());
        p.setPassport(rq.passport());
        p.setNationality(rq.nationality());
        p.setCountry(rq.country());
        p.setCity(rq.city());
        p = patientRepo.save(p);
        return toResponse(p);
    }

    public Page<PatientResponse> search(String q, Pageable pageable) {
        return patientRepo.search(q, pageable).map(this::toResponse);
    }

    public VaccinationResponse assign(Long patientId, VaccinationAssignRequest rq) {
        Patient p = patientRepo.findById(patientId).orElseThrow();
        Vaccine v = vaccineRepo.findById(rq.vaccineId()).orElseThrow();
        VaccinationCenter c = centerRepo.findById(rq.centerId()).orElseThrow();

        if (vaccRepo.existsByPatientIdAndVaccineIdAndDoseNumber(patientId, rq.vaccineId(), rq.doseNumber())) {
            throw new IllegalArgumentException("This dose is already scheduled for the patient.");
        }

        Vaccination vx = new Vaccination();
        vx.setPatient(p); vx.setVaccine(v); vx.setCenter(c);
        vx.setDoseNumber(rq.doseNumber());
        vx.setStatus(VaccinationStatus.SCHEDULED);
        vx.setScheduledDate(rq.scheduledDate());
        vx.setNotes(rq.notes());
        vx = vaccRepo.save(vx);
        return toResponse(vx);
    }

    public List<VaccinationResponse> vaccinationsForPatient(Long patientId) {
        return vaccRepo.findByPatientIdOrderByDoseNumber(patientId).stream()
                .map(this::toResponse).toList();
    }

    public VaccinationResponse updateStatus(Long vaccinationId, VaccinationUpdateStatusRequest rq) {
        Vaccination vx = vaccRepo.findById(vaccinationId).orElseThrow();
        vx.setStatus(rq.status());
        if (rq.status() == VaccinationStatus.DONE) {
            vx.setAdministeredDate(rq.administeredDate() != null ? rq.administeredDate() : LocalDate.now());
        } else {
            vx.setAdministeredDate(null);
        }
        vx.setNotes(rq.notes());
        vx = vaccRepo.save(vx);
        return toResponse(vx);
    }

    private PatientResponse toResponse(Patient p) {
        return new PatientResponse(
                p.getId(), p.getFirstName(), p.getLastName(), p.getFirstNameAr(), p.getLastNameAr(),
                p.getDateOfBirth(), p.getGender(), p.getPhone(), p.getEmail(), p.getAddress(),
                p.getCin(), p.getPassport(), p.getNationality(), p.getCountry(), p.getCity()
        );
    }

    private VaccinationResponse toResponse(Vaccination v) {
        return new VaccinationResponse(
                v.getId(), v.getPatient().getId(),
                v.getVaccine().getName(), v.getVaccine().getId(),
                v.getCenter().getName(), v.getCenter().getId(),
                v.getDoseNumber(), v.getStatus(), v.getScheduledDate(), v.getAdministeredDate(),
                v.getNotes()
        );
    }

    public PatientResponse get(Long id) {
        return toResponse(patientRepo.findById(id).orElseThrow());
    }

    public PatientResponse update(Long id, PatientUpdateRequest rq) {
        var p = patientRepo.findById(id).orElseThrow();

        // duplicate guards (only when provided)
        if (rq.cin() != null && !rq.cin().isBlank()
                && patientRepo.existsByCinIgnoreCaseAndIdNot(rq.cin(), id)) {
            throw new IllegalArgumentException("CIN already used by another patient.");
        }
        if (rq.passport() != null && !rq.passport().isBlank()
                && patientRepo.existsByPassportIgnoreCaseAndIdNot(rq.passport(), id)) {
            throw new IllegalArgumentException("Passport already used by another patient.");
        }
        if (rq.email() != null && !rq.email().isBlank()
                && patientRepo.existsByEmailIgnoreCaseAndIdNot(rq.email(), id)) {
            throw new IllegalArgumentException("Email already used by another patient.");
        }

        // apply changes
        p.setFirstName(rq.firstName());
        p.setLastName(rq.lastName());
        p.setFirstNameAr(rq.firstNameAr());
        p.setLastNameAr(rq.lastNameAr());
        p.setDateOfBirth(rq.dateOfBirth());
        p.setGender(rq.gender());
        p.setPhone(rq.phone());
        p.setEmail(rq.email());
        p.setAddress(rq.address());
        p.setCin(rq.cin());
        p.setPassport(rq.passport());
        p.setNationality(rq.nationality());
        p.setCountry(rq.country());
        p.setCity(rq.city());

        return toResponse(patientRepo.save(p));
    }

    public void delete(Long id) {
        patientRepo.deleteById(id);
    }

}
