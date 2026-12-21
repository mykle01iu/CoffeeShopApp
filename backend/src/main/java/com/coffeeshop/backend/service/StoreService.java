package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.StoreRequest;
import com.coffeeshop.backend.dto.StoreResponse;
import com.coffeeshop.backend.entity.Store;
import com.coffeeshop.backend.repository.CafeTableRepository;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.StoreRepository;
import com.coffeeshop.backend.util.VietnamPhoneNumber;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class StoreService {
    private final StoreRepository stores;
    private final CafeTableRepository tables;
    private final OrderRepository orders;

    public StoreService(StoreRepository stores, CafeTableRepository tables, OrderRepository orders) {
        this.stores = stores; this.tables = tables; this.orders = orders;
    }

    @Transactional(readOnly = true)
    public List<StoreResponse> publicStores() {
        return stores.findAllByAvailableTrueOrderByNameAsc().stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public StoreResponse publicStore(Long id) {
        Store store = stores.findById(id).filter(s -> Boolean.TRUE.equals(s.getAvailable()))
                .orElseThrow(() -> notFound("Store not found"));
        return response(store);
    }

    @Transactional(readOnly = true)
    public List<StoreResponse> adminStores() { return stores.findAll().stream().map(this::response).toList(); }

    @Transactional
    public StoreResponse create(StoreRequest request) {
        validate(request);
        if (stores.existsByCodeIgnoreCase(request.code().trim())) throw conflict("Store code already exists");
        Store store = new Store();
        apply(store, request);
        try { return response(stores.saveAndFlush(store)); }
        catch (DataIntegrityViolationException ex) { throw conflict("Store code already exists"); }
    }

    @Transactional
    public StoreResponse update(Long id, StoreRequest request) {
        validate(request);
        Store store = stores.findById(id).orElseThrow(() -> notFound("Store not found"));
        if (!store.getCode().equalsIgnoreCase(request.code().trim()) && stores.existsByCodeIgnoreCase(request.code().trim()))
            throw conflict("Store code already exists");
        apply(store, request);
        try { return response(stores.saveAndFlush(store)); }
        catch (DataIntegrityViolationException ex) { throw conflict("Store code already exists"); }
    }

    @Transactional
    public void delete(Long id) {
        Store store = stores.findById(id).orElseThrow(() -> notFound("Store not found"));
        if (orders.existsByStoreId(id)) throw conflict("A store with order history cannot be deleted; set available=false instead");
        tables.deleteAll(tables.findAllByStore_IdOrderByTableNumberAsc(id));
        stores.delete(store);
    }

    private void validate(StoreRequest r) {
        if (r == null || r.code() == null || r.code().isBlank() || r.name() == null || r.name().isBlank()
                || r.address() == null || r.address().isBlank()) throw bad("Store fields are invalid");
        if ((r.openingTime() == null) != (r.closingTime() == null)) throw bad("Opening and closing time must be set together");
        try { VietnamPhoneNumber.normalize(r.phone()); }
        catch (IllegalArgumentException ex) { throw bad("Store phone is invalid"); }
    }

    private void apply(Store s, StoreRequest r) {
        s.setCode(r.code().trim()); s.setName(r.name().trim()); s.setAddress(r.address().trim());
        s.setPhone(VietnamPhoneNumber.normalize(r.phone())); s.setOpeningTime(r.openingTime()); s.setClosingTime(r.closingTime());
        s.setIsOpen(r.isOpen() == null ? (s.getIsOpen() == null || s.getIsOpen()) : r.isOpen());
        s.setAvailable(r.available() == null ? (s.getAvailable() == null || s.getAvailable()) : r.available());
    }

    private StoreResponse response(Store s) {
        return new StoreResponse(s.getId(), s.getCode(), s.getName(), s.getAddress(), s.getPhone(), s.getOpeningTime(),
                s.getClosingTime(), s.getIsOpen(), s.getAvailable(), s.getCreatedAt(), s.getUpdatedAt());
    }
    private ResponseStatusException notFound(String m) { return new ResponseStatusException(HttpStatus.NOT_FOUND, m); }
    private ResponseStatusException bad(String m) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, m); }
    private ResponseStatusException conflict(String m) { return new ResponseStatusException(HttpStatus.CONFLICT, m); }
}
