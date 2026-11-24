package com.adnan.bankapp.profile.entity;

import com.bankapp.common.enums.UserStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
public class Profile {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    private String address;

    private LocalDate dateOfBirth;
    @Column(nullable = false)
    private String branchCode;
    @Enumerated(EnumType.STRING)
    private UserStatus status;

}
