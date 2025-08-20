package com.example.AuthApp.vaccination.model;

import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;
import java.time.LocalDate;

@Entity
@Table(name="vaccinations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"patient_id","vaccine_id","doseNumber"})
)
@Getter @Setter
public class Vaccination {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) private Patient patient;
    @ManyToOne(optional = false) private Vaccine vaccine;
    @ManyToOne(optional = false) private VaccinationCenter center;

    @Column(nullable = false) private Integer doseNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private VaccinationStatus status;

    @Column(nullable = false) private LocalDate scheduledDate;
    private LocalDate administeredDate;

    @Column(length = 800) private String notes;
}
