package com.booknest.order.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "addresses")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int addressId;

    private int customerId;
    private String fullName;
    private String mobileNumber;
    private String flatNumber;
    private String city;
    private String state;
    private int pincode;
}
