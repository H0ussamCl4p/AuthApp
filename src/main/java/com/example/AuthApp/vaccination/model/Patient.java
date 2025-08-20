package com.example.AuthApp.vaccination.model;

import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;
import java.time.LocalDate;
import java.util.ArrayList; import java.util.List;

@Entity
@Table(name = "patients",
        indexes = {
                @Index(columnList = "cin"), @Index(columnList = "passport"), @Index(columnList = "email")
        }
)
@Getter @Setter
public class Patient {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private String firstName;
    @Column(nullable = false) private String lastName;
    private String firstNameAr;
    private String lastNameAr;

    @Column(nullable = false) private LocalDate dateOfBirth;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Gender gender;

    private String phone;
    private String email;
    @Column(length = 600) private String address;
    private String cin;
    private String passport;
    private String nationality;
    private String country;
    private String city;

    @OneToMany(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Vaccination> vaccinations = new ArrayList<>();
}
