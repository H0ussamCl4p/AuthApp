package com.example.AuthApp.vaccination.repo;

import com.example.AuthApp.vaccination.model.Vaccination;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VaccinationRepository extends JpaRepository<Vaccination, Long> {
    List<Vaccination> findByPatientIdOrderByDoseNumber(Long patientId);
    boolean existsByPatientIdAndVaccineIdAndDoseNumber(Long patientId, Long vaccineId, Integer doseNumber);
}
