package com.shjungdev.flashsale.User.model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="user_id" , updatable = false , nullable = false)
    private UUID userId;

    @Column(name = "name" , nullable = false)
    private String name;

    @Column(name = "email_address" , nullable = false , unique = true)
    private String emailAddress;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;


    /**
     * One-to-many relationship with Reservations
     * mappedBy matches the 'user' filed in Reservation entity
     */

    /**
    @OneToMany(mappedBy = "user" , cascade = CascadeType.ALL , orphanRemoval = true)
    private List<Reservation> reservations;
    */

    /**
     * One-to-many relationships with Bookings
     * mappedBy matches the 'user' field in Booking entity
     */

    /**
    @OneToMany(mappedBy = "user" , cascade = CascadeType.ALL , orphanRemoval = true)
    private List<Booking> bookings;
    **/

    @PrePersist
    protected void onCreate(){
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }


    @PreUpdate
    protected void onUpdate(){
        this.updatedAt = Instant.now();
    }

    public void softDelete(){
        this.deletedAt = Instant.now();
    }
}
