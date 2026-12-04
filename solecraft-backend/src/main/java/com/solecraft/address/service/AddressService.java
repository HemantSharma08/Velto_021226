package com.solecraft.address.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.address.dto.AddressRequest;
import com.solecraft.address.dto.AddressResponse;
import com.solecraft.address.entity.Address;
import com.solecraft.address.mapper.AddressMapper;
import com.solecraft.address.repository.AddressRepository;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final AddressMapper addressMapper;

    @Transactional(readOnly = true)
    public List<AddressResponse> getMyAddresses() {
        User user = getAuthenticatedCustomer();
        return addressRepository.findByUserIdOrderByDefaultAddressDescUpdatedAtDesc(user.getId())
                .stream()
                .map(addressMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressResponse getMyAddress(Long addressId) {
        User user = getAuthenticatedCustomer();
        Address address = getOwnedAddress(addressId, user.getId());
        return addressMapper.toResponse(address);
    }

    public AddressResponse createAddress(AddressRequest request) {
        User user = getAuthenticatedCustomer();
        boolean isFirst = addressRepository.countByUserId(user.getId()) == 0;
        boolean makeDefault = isFirst || Boolean.TRUE.equals(request.getDefaultAddress());

        if (makeDefault) {
            clearDefaultFlag(user.getId());
        }

        Address address = addressMapper.toEntity(request);
        address.setUser(user);
        address.setFullName(request.getFullName().trim());
        address.setPhone(request.getPhone().trim());
        address.setAddressLine1(request.getAddressLine1().trim());
        address.setAddressLine2(request.getAddressLine2() != null ? request.getAddressLine2().trim() : null);
        address.setCity(request.getCity().trim());
        address.setState(request.getState().trim());
        address.setPostalCode(request.getPostalCode().trim());
        address.setCountry(request.getCountry().trim());
        address.setDefaultAddress(makeDefault);

        return addressMapper.toResponse(addressRepository.save(address));
    }

    public AddressResponse updateAddress(Long addressId, AddressRequest request) {
        User user = getAuthenticatedCustomer();
        Address address = getOwnedAddress(addressId, user.getId());

        if (Boolean.TRUE.equals(request.getDefaultAddress())) {
            clearDefaultFlag(user.getId());
            address.setDefaultAddress(true);
        }

        addressMapper.updateEntity(request, address);
        address.setFullName(request.getFullName().trim());
        address.setPhone(request.getPhone().trim());
        address.setAddressLine1(request.getAddressLine1().trim());
        address.setAddressLine2(request.getAddressLine2() != null ? request.getAddressLine2().trim() : null);
        address.setCity(request.getCity().trim());
        address.setState(request.getState().trim());
        address.setPostalCode(request.getPostalCode().trim());
        address.setCountry(request.getCountry().trim());

        return addressMapper.toResponse(addressRepository.save(address));
    }

    public AddressResponse setDefaultAddress(Long addressId) {
        User user = getAuthenticatedCustomer();
        Address address = getOwnedAddress(addressId, user.getId());

        clearDefaultFlag(user.getId());
        address.setDefaultAddress(true);

        return addressMapper.toResponse(addressRepository.save(address));
    }

    public void deleteAddress(Long addressId) {
        User user = getAuthenticatedCustomer();
        Address address = getOwnedAddress(addressId, user.getId());
        boolean wasDefault = address.isDefaultAddress();

        addressRepository.delete(address);

        if (wasDefault) {
            List<Address> remaining = addressRepository
                    .findByUserIdOrderByDefaultAddressDescUpdatedAtDesc(user.getId());
            if (!remaining.isEmpty()) {
                remaining.get(0).setDefaultAddress(true);
                addressRepository.save(remaining.get(0));
            }
        }
    }

    public Address getOwnedAddressEntity(Long addressId, Long userId) {
        return getOwnedAddress(addressId, userId);
    }

    private Address getOwnedAddress(Long addressId, Long userId) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found with id: " + addressId));

        if (!address.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to access another customer's address.");
        }
        return address;
    }

    private void clearDefaultFlag(Long userId) {
        List<Address> existing = addressRepository
                .findByUserIdOrderByDefaultAddressDescUpdatedAtDesc(userId);
        for (Address addr : existing) {
            if (addr.isDefaultAddress()) {
                addr.setDefaultAddress(false);
                addressRepository.save(addr);
            }
        }
    }

    private User getAuthenticatedCustomer() {
        String email = SecurityUtils.getCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated customer not found: " + email));
    }
}
