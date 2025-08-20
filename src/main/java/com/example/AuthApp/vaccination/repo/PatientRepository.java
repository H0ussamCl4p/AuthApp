package com.example.AuthApp.vaccination.repo;

import com.example.AuthApp.vaccination.model.Patient;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    @Query("""
      select p from Patient p
      where (:q is null or :q = '' or
            lower(p.firstName) like lower(concat('%', :q, '%')) or
            lower(p.lastName)  like lower(concat('%', :q, '%')) or
            lower(p.email)     like lower(concat('%', :q, '%')) or
            p.cin like concat('%', :q, '%') or
            p.passport like concat('%', :q, '%'))
      """)
    Page<Patient> search(@Param("q") String q, Pageable pageable);

    boolean existsByCinIgnoreCaseAndIdNot(String cin, Long id);
    boolean existsByPassportIgnoreCaseAndIdNot(String passport, Long id);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

}
