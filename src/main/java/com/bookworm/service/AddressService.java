package com.bookworm.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookworm.dto.AddressRequest;
import com.bookworm.dto.AddressResponse;
import com.bookworm.entity.Address;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.UserRepository;

@Service
@Transactional
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> list(UUID userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescFullNameAsc(userId).stream()
                .map(AddressResponse::from).toList();
    }

    public AddressResponse create(UUID userId, AddressRequest request) {
        // The first address becomes the default; otherwise honour the request flag.
        boolean makeDefault = Boolean.TRUE.equals(request.isDefault()) || !addressRepository.existsByUserId(userId);
        if (makeDefault) {
            List<Address> existing = addressRepository.findByUserIdOrderByDefaultAddressDescFullNameAsc(userId);
            existing.stream().filter(Address::isDefaultAddress).forEach(a -> a.setDefaultAddress(false));
        }

        Address address = new Address();
        address.setUser(userRepository.getReferenceById(userId));
        address.setLabel(request.label());
        address.setFullName(request.fullName().trim());
        address.setPhone(request.phone().trim());
        address.setLine1(request.line1().trim());
        address.setLine2(request.line2());
        address.setCity(request.city().trim());
        address.setState(request.state().trim());
        address.setPostalCode(request.postalCode());
        address.setCountry(request.country().trim());
        address.setDefaultAddress(makeDefault);
        return AddressResponse.from(addressRepository.save(address));
    }
}
