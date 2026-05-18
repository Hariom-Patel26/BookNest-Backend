package com.booknest.order.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAddressRequest {
    private int customerId;
    private String fullName;
    private String mobileNumber;
    private String flatNumber;
    private String city;
    private String state;
    private int pincode;
}
