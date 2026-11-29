package com.neurosync.kinemo.iam.domain.model.aggregates;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity @Table(name = "iam_users", uniqueConstraints = @UniqueConstraint(name = "uk_iam_user_email", columnNames = "email"))
@Getter
public class User {
    public enum Role { PARENT, CAREGIVER, PSYCHOLOGIST }
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "iam_user_ids")
    @SequenceGenerator(name = "iam_user_ids", sequenceName = "iam_user_ids", initialValue = 10000, allocationSize = 1)
    private Long id;
    @Column(nullable = false, length = 254) private String email;
    @JsonIgnore @Column(nullable = false, length = 100) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Role role;
    @Column(nullable = false, length = 80) private String firstName;
    @Column(nullable = false, length = 80) private String lastName;
    @Column(length = 30) private String phone;
    @Column(nullable = false) private Instant createdAt;
    protected User() {}
    public void updateProfile(String firstName, String lastName, String phone) {
        if (firstName == null || firstName.isBlank() || firstName.strip().length() > 80
                || lastName == null || lastName.isBlank() || lastName.strip().length() > 80
                || (phone != null && phone.strip().length() > 30)) {
            throw new IllegalArgumentException("Datos personales inválidos");
        }
        this.firstName = firstName.strip();
        this.lastName = lastName.strip();
        this.phone = phone == null ? "" : phone.strip();
    }
    public User(String email, String hash, Role role, String firstName, String lastName, String phone) {
        this.email = email; passwordHash = hash; this.role = role;
        this.firstName = firstName.strip(); this.lastName = lastName.strip(); this.phone = phone == null ? "" : phone.strip();
        createdAt = Instant.now();
    }
}
