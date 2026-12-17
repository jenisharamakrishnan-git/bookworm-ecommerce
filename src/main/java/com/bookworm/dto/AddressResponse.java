package com.bookworm.dto;

import java.util.UUID;

import com.bookworm.entity.Address;

public record AddressResponse(UUID id, String label, String fullName, String phone, String line1, String line2,
                              String city, String state, String postalCode, String country, boolean isDefault) {

    public static AddressResponse from(Address a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getFullName(), a.getPhone(), a.getLine1(),
                a.getLine2(), a.getCity(), a.getState(), a.getPostalCode(), a.getCountry(),
                a.isDefaultAddress());
    }
}
