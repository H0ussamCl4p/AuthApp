package com.example.AuthApp.vaccination.model;

import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;

@Entity @Table(name="centers")
@Getter @Setter
public class VaccinationCenter {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private String name;
    private String address;
    private String city;
    private String country;
    private String phone;
    private String email;
}
