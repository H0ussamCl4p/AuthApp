package com.example.AuthApp.vaccination.repo;

import com.example.AuthApp.vaccination.model.VaccinationCenter;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CenterRepository extends JpaRepository<VaccinationCenter, Long> {
    List<VaccinationCenter> findByNameContainingIgnoreCaseOrCityContainingIgnoreCase(String name, String city);
}
