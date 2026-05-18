package com.booknest.order.dto.response;

import com.booknest.order.entity.Address;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddressResponse {
    private int addressId;
    private String fullName;
    private String mobileNumber;
    private String flatNumber;
    private String city;
    private String state;
    private int pincode;

    public static AddressResponse from(Address a) {
        if (a == null) return null;
        return AddressResponse.builder()
            .addressId(a.getAddressId())
            .fullName(a.getFullName())
            .mobileNumber(a.getMobileNumber())
            .flatNumber(a.getFlatNumber())
            .city(a.getCity())
            .state(a.getState())
            .pincode(a.getPincode())
            .build();
    }
}
