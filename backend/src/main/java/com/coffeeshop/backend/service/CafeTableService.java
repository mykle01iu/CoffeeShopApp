package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.CafeTableRequest;
import com.coffeeshop.backend.dto.CafeTableResponse;
import com.coffeeshop.backend.dto.ResolvedTableResponse;
import com.coffeeshop.backend.entity.CafeTable;
import com.coffeeshop.backend.entity.Store;
import com.coffeeshop.backend.repository.CafeTableRepository;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.StoreRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;

@Service
public class CafeTableService {
    private final CafeTableRepository tables;
    private final StoreRepository stores;
    private final OrderRepository orders;
    public CafeTableService(CafeTableRepository tables, StoreRepository stores, OrderRepository orders) {
        this.tables = tables; this.stores = stores; this.orders = orders;
    }

    @Transactional(readOnly = true)
    public List<CafeTableResponse> publicTables(Long storeId) {
        requireOpenStore(storeId);
        return tables.findAllByStore_IdOrderByTableNumberAsc(storeId).stream()
                .filter(t -> Boolean.TRUE.equals(t.getAvailable())).map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public ResolvedTableResponse resolve(String code) {
        CafeTable table = tables.findByQrCode(normalizeQr(code)).orElseThrow(() -> notFound("Table QR is invalid"));
        if (!Boolean.TRUE.equals(table.getAvailable()) || "INACTIVE".equals(table.getServiceStatus()))
            throw conflict("Table is inactive");
        requireOpenStore(table.getStore().getId());
        return new ResolvedTableResponse(table.getId(), table.getStore().getId(), table.getStore().getName(),
                table.getTableNumber(), table.getTableName(), table.getCapacity(), table.getServiceStatus());
    }

    @Transactional(readOnly = true)
    public List<CafeTableResponse> adminTables(Long storeId, Boolean available, String serviceStatus) {
        String status = serviceStatus == null || serviceStatus.isBlank() ? null : serviceStatus.trim().toUpperCase(Locale.ROOT);
        if (status != null && !List.of("AVAILABLE", "OCCUPIED", "INACTIVE").contains(status)) throw bad("Table status is invalid");
        return tables.findAll().stream().filter(t -> storeId == null || t.getStore().getId().equals(storeId))
                .filter(t -> available == null || t.getAvailable().equals(available))
                .filter(t -> status == null || t.getServiceStatus().equals(status)).map(this::response).toList();
    }

    @Transactional
    public CafeTableResponse create(CafeTableRequest request) {
        validate(request);
        Store store = requireOpenStore(request.storeId());
        if (tables.existsByStore_IdAndTableNumberIgnoreCase(store.getId(), request.tableNumber().trim()))
            throw conflict("Table number already exists in this store");
        CafeTable table = new CafeTable(); table.setStore(store); table.setTableNumber(request.tableNumber().trim());
        table.setTableName(trim(request.tableName())); table.setCapacity(request.capacity());
        boolean available = request.available() == null || request.available();
        table.setAvailable(available); table.setServiceStatus(available ? "AVAILABLE" : "INACTIVE");
        try { return response(tables.saveAndFlush(table)); }
        catch (DataIntegrityViolationException ex) { throw conflict("Table number already exists in this store"); }
    }

    @Transactional
    public CafeTableResponse update(Long id, CafeTableRequest request) {
        validate(request);
        CafeTable table = tables.findByIdForUpdate(id).orElseThrow(() -> notFound("Table not found"));
        Store store = requireOpenStore(request.storeId());
        if ((!table.getStore().getId().equals(store.getId()) || !table.getTableNumber().equalsIgnoreCase(request.tableNumber().trim()))
                && tables.existsByStore_IdAndTableNumberIgnoreCase(store.getId(), request.tableNumber().trim()))
            throw conflict("Table number already exists in this store");
        table.setStore(store); table.setTableNumber(request.tableNumber().trim()); table.setTableName(trim(request.tableName()));
        table.setCapacity(request.capacity());
        if (request.available() != null) table.setAvailable(request.available());
        long active = orders.countActiveByTableId(id);
        table.setServiceStatus(!Boolean.TRUE.equals(table.getAvailable()) ? "INACTIVE" : active > 0 ? "OCCUPIED" : "AVAILABLE");
        try { return response(tables.saveAndFlush(table)); }
        catch (DataIntegrityViolationException ex) { throw conflict("Table number already exists in this store"); }
    }

    @Transactional
    public void delete(Long id) {
        CafeTable table = tables.findByIdForUpdate(id).orElseThrow(() -> notFound("Table not found"));
        if (orders.existsByTableId(id)) throw conflict("A table with order history cannot be deleted; set available=false instead");
        tables.delete(table);
    }

    @Transactional
    public CafeTable lockForOrder(Long storeId, Long tableId, String code) {
        CafeTable found;
        if (tableId != null) found = tables.findById(tableId).orElseThrow(() -> notFound("Table not found"));
        else found = tables.findByQrCode(normalizeQr(code)).orElseThrow(() -> notFound("Table QR is invalid"));
        CafeTable table = tables.findByIdForUpdate(found.getId()).orElseThrow(() -> notFound("Table not found"));
        validateOrderable(table, storeId);
        return table;
    }

    @Transactional(readOnly = true)
    public CafeTable validateForPreview(Long storeId, Long tableId, String code) {
        CafeTable table = tableId != null ? tables.findById(tableId).orElseThrow(() -> notFound("Table not found"))
                : tables.findByQrCode(normalizeQr(code)).orElseThrow(() -> notFound("Table QR is invalid"));
        validateOrderable(table, storeId);
        return table;
    }

    @Transactional
    public void markOccupied(CafeTable table) {
        CafeTable locked = tables.findByIdForUpdate(table.getId()).orElseThrow(() -> notFound("Table not found"));
        if (!Boolean.TRUE.equals(locked.getAvailable())) throw conflict("Table is inactive");
        locked.setServiceStatus("OCCUPIED");
        tables.save(locked);
    }

    @Transactional
    public void refreshStatus(Long tableId) {
        CafeTable table = tables.findByIdForUpdate(tableId).orElse(null);
        if (table == null) return;
        long active = orders.countActiveByTableId(tableId);
        table.setServiceStatus(!Boolean.TRUE.equals(table.getAvailable()) ? "INACTIVE" : active > 0 ? "OCCUPIED" : "AVAILABLE");
    }

    @Transactional(readOnly = true)
    public Store validateStoreForPickup(Long storeId) {
        if (storeId == null || storeId < 1) throw bad("A valid storeId is required for PICKUP");
        Store store = requireOpenStore(storeId);
        if (!Boolean.TRUE.equals(store.getIsOpen())) throw conflict("Store is closed");
        return store;
    }

    private void validateOrderable(CafeTable table, Long storeId) {
        if (storeId != null && !table.getStore().getId().equals(storeId)) throw bad("Table does not belong to the selected store");
        Store store = requireOpenStore(table.getStore().getId());
        if (!Boolean.TRUE.equals(table.getAvailable()) || "INACTIVE".equals(table.getServiceStatus())) throw conflict("Table is inactive");
        if (!Boolean.TRUE.equals(store.getIsOpen())) throw conflict("Store is closed");
    }
    private Store requireOpenStore(Long id) {
        Store store = stores.findById(id).filter(s -> Boolean.TRUE.equals(s.getAvailable())).orElseThrow(() -> notFound("Store not found"));
        return store;
    }
    private void validate(CafeTableRequest r) {
        if (r == null || r.storeId() == null || r.storeId() < 1 || r.tableNumber() == null || r.tableNumber().isBlank()
                || r.capacity() == null || r.capacity() < 1 || r.capacity() > 50) throw bad("Table fields are invalid");
    }
    private String normalizeQr(String code) {
        if (code == null || !code.matches("MM:TABLE:[A-Fa-f0-9]{32}")) throw bad("Table QR code is invalid");
        return code.toUpperCase(Locale.ROOT);
    }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private CafeTableResponse response(CafeTable t) { return new CafeTableResponse(t.getId(), t.getStore().getId(), t.getStore().getName(),
            t.getTableNumber(), t.getTableName(), t.getCapacity(), t.getQrCode(), t.getAvailable(), t.getServiceStatus(), t.getCreatedAt(), t.getUpdatedAt()); }
    private ResponseStatusException notFound(String m) { return new ResponseStatusException(HttpStatus.NOT_FOUND, m); }
    private ResponseStatusException bad(String m) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, m); }
    private ResponseStatusException conflict(String m) { return new ResponseStatusException(HttpStatus.CONFLICT, m); }
}
