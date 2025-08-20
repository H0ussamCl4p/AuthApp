package com.example.AuthApp.vaccination.model;

import jakarta.persistence.*;
import lombok.Getter; import lombok.Setter;

@Entity @Table(name="vaccines", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
@Getter @Setter
public class Vaccine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private String name;
    @Column(nullable = false) private String code;
    private String manufacturer;
    private Integer requiredDoses;
}
