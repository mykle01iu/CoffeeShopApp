package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.AddressRequest;
import com.coffeeshop.backend.dto.AddressResponse;
import com.coffeeshop.backend.entity.Address;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.AddressRepository;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.util.VietnamPhoneNumber;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AddressService {
    private static final Set<String> LABELS = Set.of("HOME", "WORK", "OTHER");
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> getAddresses(Authentication authentication) {
        User user = currentUser(authentication, false);
        return addressRepository.findAllByUser_IdOrderByIsDefaultDescIdDesc(user.getId())
                .stream().map(AddressResponse::from).toList();
    }

    @Transactional
    public AddressResponse create(Authentication authentication, AddressRequest request) {
        User user = currentUser(authentication, true);
        Address address = new Address();
        apply(address, request);
        address.setUser(user);
        boolean makeDefault = Boolean.TRUE.equals(request.isDefault())
                || addressRepository.countByUser_Id(user.getId()) == 0;
        if (makeDefault) clearDefault(user.getId(), null);
        address.setIsDefault(makeDefault);
        return AddressResponse.from(addressRepository.saveAndFlush(address));
    }

    @Transactional
    public AddressResponse update(Authentication authentication, Long id, AddressRequest request) {
        User user = currentUser(authentication, true);
        Address address = ownedAddress(id, user.getId());
        apply(address, request);
        if (Boolean.TRUE.equals(request.isDefault())) {
            clearDefault(user.getId(), id);
            address.setIsDefault(true);
        } else if (Boolean.FALSE.equals(request.isDefault())) {
            address.setIsDefault(false);
        }
        return AddressResponse.from(addressRepository.saveAndFlush(address));
    }

    @Transactional
    public void delete(Authentication authentication, Long id) {
        User user = currentUser(authentication, true);
        addressRepository.delete(ownedAddress(id, user.getId()));
    }

    @Transactional
    public AddressResponse setDefault(Authentication authentication, Long id) {
        User user = currentUser(authentication, true);
        Address address = ownedAddress(id, user.getId());
        clearDefault(user.getId(), id);
        address.setIsDefault(true);
        return AddressResponse.from(addressRepository.saveAndFlush(address));
    }

    private void apply(Address address, AddressRequest request) {
        if (request == null) throw badRequest("Address data is required");
        String label = required(request.label(), "Label").toUpperCase(Locale.ROOT);
        if (!LABELS.contains(label)) throw badRequest("Label must be HOME, WORK, or OTHER");
        String customLabel = optional(request.customLabel());
        if ("OTHER".equals(label) && customLabel == null) {
            throw badRequest("Custom label is required for OTHER addresses");
        }
        String phone;
        try {
            phone = VietnamPhoneNumber.normalize(required(request.receiverPhone(), "Receiver phone"));
        } catch (IllegalArgumentException ex) {
            throw badRequest("Vietnamese receiver phone number is invalid");
        }
        address.setLabel(label);
        address.setCustomLabel("OTHER".equals(label) ? customLabel : null);
        address.setReceiverName(required(request.receiverName(), "Receiver name"));
        address.setReceiverPhone(phone);
        address.setStreet(required(request.street(), "Street"));
        address.setWard(required(request.ward(), "Ward"));
        address.setDistrict(required(request.district(), "District"));
        address.setProvince(required(request.province(), "Province"));
        address.setDetail(optional(request.detail()));
        address.setLatitude(request.latitude());
        address.setLongitude(request.longitude());
    }

    private void clearDefault(Long userId, Long exceptId) {
        addressRepository.findByUser_IdAndIsDefaultTrue(userId)
                .filter(existing -> !existing.getId().equals(exceptId))
                .ifPresent(existing -> {
                    existing.setIsDefault(false);
                    addressRepository.saveAndFlush(existing);
                });
    }

    private Address ownedAddress(Long id, Long userId) {
        return addressRepository.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
    }

    private User currentUser(Authentication authentication, boolean lock) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        User found = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (!lock) return found;
        return userRepository.findByIdForAddressUpdate(found.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private String required(String value, String field) {
        if (value == null || value.isBlank()) throw badRequest(field + " is required");
        return value.trim();
    }

    private String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
