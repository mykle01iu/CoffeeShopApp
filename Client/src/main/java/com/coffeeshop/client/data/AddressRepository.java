package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.dto.AddressDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.ui.common.AvatarProvider;
import com.coffeeshop.client.ui.common.NetworkUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Kho địa chỉ giao hàng theo từng tài khoản, đồng bộ với /api/me/addresses. */
public final class AddressRepository {
    public interface Listener { void onAddressesChanged(List<Address> addresses); }
    private static final String PREF_PREFIX = "shared_address_book_";
    private static final String LEGACY_PREF = "shared_address_book";
    private static final String KEY = "addresses", KEY_SELECTED = "selected_id";
    private static AddressRepository instance;
    private final Context appContext;
    private String currentAccountKey;
    private SharedPreferences prefs;
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private List<Address> addresses;
    private String selectedId;

    private AddressRepository(Context c) {
        this.appContext = c.getApplicationContext();
        reloadForCurrentAccount();
    }

    private static String resolveAccountKey(Context c) {
        Context app = c.getApplicationContext();
        if (!SessionManager.isLoggedIn(app)) return "guest";
        long userId = AvatarProvider.getCurrentUserId(app);
        if (userId > 0L) return "id_" + userId;
        String email = SessionManager.getEmail(app);
        if (email != null && !email.trim().isEmpty()) {
            return email.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        }
        return "guest";
    }

    private synchronized void ensureAccount() {
        String key = resolveAccountKey(appContext);
        if (!key.equals(currentAccountKey)) {
            reloadForCurrentAccount();
        }
    }

    private synchronized void reloadForCurrentAccount() {
        currentAccountKey = resolveAccountKey(appContext);
        prefs = appContext.getSharedPreferences(PREF_PREFIX + currentAccountKey, Context.MODE_PRIVATE);
        addresses = read();
        selectedId = prefs.getString(KEY_SELECTED, null);
    }

    public static synchronized AddressRepository get(Context c) {
        if (instance == null) {
            instance = new AddressRepository(c);
        } else {
            instance.ensureAccount();
        }
        return instance;
    }

    public static synchronized void clearCache(Context c) {
        if (c == null) return;
        Context app = c.getApplicationContext();
        String key = resolveAccountKey(app);
        app.getSharedPreferences(PREF_PREFIX + key, Context.MODE_PRIVATE).edit().clear().apply();
        app.getSharedPreferences(PREF_PREFIX + "guest", Context.MODE_PRIVATE).edit().clear().apply();
        app.getSharedPreferences(LEGACY_PREF, Context.MODE_PRIVATE).edit().clear().apply();
        if (instance != null) {
            instance.addresses = new ArrayList<>();
            instance.selectedId = null;
            instance.currentAccountKey = null;
            for (Listener l : instance.listeners) l.onAddressesChanged(Collections.emptyList());
        }
    }

    public void syncFromServer(Context context, Runnable onDone) {
        Context app = context != null ? context.getApplicationContext() : appContext;
        if (!SessionManager.isLoggedIn(app) || !NetworkUtils.isOnline(app)) {
            if (onDone != null) onDone.run();
            return;
        }
        final String requestAccountKey = resolveAccountKey(app);
        ApiClient.get(app).getMyAddresses().enqueue(new Callback<List<AddressDto>>() {
            @Override
            public void onResponse(Call<List<AddressDto>> call, Response<List<AddressDto>> response) {
                if (response.isSuccessful() && response.body() != null
                        && requestAccountKey.equals(resolveAccountKey(app))) {
                    List<Address> mapped = new ArrayList<>();
                    for (AddressDto dto : response.body()) {
                        Address item = fromDto(dto);
                        if (item != null) mapped.add(item);
                    }
                    synchronized (AddressRepository.this) {
                        ensureAccount();
                        addresses = mapped;
                        boolean selectedStillExists = false;
                        if (selectedId != null) {
                            for (Address a : addresses) {
                                if (selectedId.equals(a.id)) {
                                    selectedStillExists = true;
                                    break;
                                }
                            }
                        }
                        if (!selectedStillExists) {
                            Address def = getDefault();
                            selectedId = def != null ? def.id : null;
                            prefs.edit().putString(KEY_SELECTED, selectedId).apply();
                        }
                        save();
                    }
                }
                if (onDone != null) onDone.run();
            }

            @Override
            public void onFailure(Call<List<AddressDto>> call, Throwable t) {
                if (onDone != null) onDone.run();
            }
        });
    }

    public synchronized List<Address> getAddresses() { ensureAccount(); return Collections.unmodifiableList(new ArrayList<>(addresses)); }
    public void addListener(Listener l) { if (l != null) listeners.addIfAbsent(l); }
    public void removeListener(Listener l) { listeners.remove(l); }
    public synchronized Address add(Address a) { ensureAccount(); boolean first = addresses.isEmpty(); Address saved = new Address(UUID.randomUUID().toString(), a.receiverName, a.phone, a.street, a.ward, a.district, a.city, a.label, first || a.isDefault); if (saved.isDefault) for (int i = 0; i < addresses.size(); i++) addresses.set(i, addresses.get(i).withDefault(false)); addresses.add(saved); save(); pushCreate(saved); return saved; }
    public synchronized void update(Address a) { ensureAccount(); for (int i = 0; i < addresses.size(); i++) if (addresses.get(i).id.equals(a.id)) { if (a.isDefault) clearDefaults(); addresses.set(i, a); save(); pushUpdate(a); return; } }
    public synchronized void replaceId(String oldId, String newId) { ensureAccount(); if (oldId == null || newId == null) return; for (int i = 0; i < addresses.size(); i++) { Address a = addresses.get(i); if (oldId.equals(a.id)) { addresses.set(i, new Address(newId, a.receiverName, a.phone, a.street, a.ward, a.district, a.city, a.label, a.isDefault)); if (oldId.equals(selectedId)) setSelected(newId); save(); return; } } }
    public synchronized void delete(String id) { ensureAccount(); boolean wasDefault = false; for (Address a : addresses) if (a.id.equals(id)) wasDefault = a.isDefault; for (int i = addresses.size() - 1; i >= 0; i--) if (addresses.get(i).id.equals(id)) addresses.remove(i); if (wasDefault && !addresses.isEmpty()) addresses.set(0, addresses.get(0).withDefault(true)); save(); pushDelete(id); }
    public synchronized void setDefault(String id) { ensureAccount(); for (int i = 0; i < addresses.size(); i++) addresses.set(i, addresses.get(i).withDefault(addresses.get(i).id.equals(id))); save(); pushSetDefault(id); }
    public synchronized Address getDefault() { ensureAccount(); for (Address a : addresses) if (a.isDefault) return a; return addresses.isEmpty() ? null : addresses.get(0); }
    public synchronized void setSelected(String id) { ensureAccount(); selectedId = id; prefs.edit().putString(KEY_SELECTED, id).apply(); }
    public synchronized Address getSelected() { ensureAccount(); if (selectedId != null) for (Address a : addresses) if (a.id.equals(selectedId)) return a; return getDefault(); }
    private void clearDefaults() { for (int i = 0; i < addresses.size(); i++) addresses.set(i, addresses.get(i).withDefault(false)); }

    private void pushCreate(Address local) {
        if (!canSync()) return;
        final String accountKey = resolveAccountKey(appContext);
        ApiClient.get(appContext).createAddress(toDto(local)).enqueue(new Callback<AddressDto>() {
            @Override
            public void onResponse(Call<AddressDto> call, Response<AddressDto> response) {
                if (response.isSuccessful() && response.body() != null && response.body().id != null
                        && accountKey.equals(resolveAccountKey(appContext))) {
                    replaceId(local.id, String.valueOf(response.body().id));
                }
            }

            @Override
            public void onFailure(Call<AddressDto> call, Throwable t) { }
        });
    }

    private void pushUpdate(Address address) {
        if (!canSync()) return;
        Long backendId = parseBackendId(address.id);
        if (backendId == null) {
            pushCreate(address);
            return;
        }
        final String accountKey = resolveAccountKey(appContext);
        ApiClient.get(appContext).updateAddress(backendId, toDto(address)).enqueue(new Callback<AddressDto>() {
            @Override
            public void onResponse(Call<AddressDto> call, Response<AddressDto> response) {
                if (response.isSuccessful() && accountKey.equals(resolveAccountKey(appContext))) {
                    syncFromServer(appContext, null);
                }
            }

            @Override
            public void onFailure(Call<AddressDto> call, Throwable t) { }
        });
    }

    private void pushDelete(String id) {
        if (!canSync()) return;
        Long backendId = parseBackendId(id);
        if (backendId == null) return;
        ApiClient.get(appContext).deleteAddress(backendId).enqueue(new Callback<Void>() {
            @Override public void onResponse(Call<Void> call, Response<Void> response) { }
            @Override public void onFailure(Call<Void> call, Throwable t) { }
        });
    }

    private void pushSetDefault(String id) {
        if (!canSync()) return;
        Long backendId = parseBackendId(id);
        if (backendId == null) return;
        final String accountKey = resolveAccountKey(appContext);
        ApiClient.get(appContext).setDefaultAddress(backendId).enqueue(new Callback<AddressDto>() {
            @Override
            public void onResponse(Call<AddressDto> call, Response<AddressDto> response) {
                if (response.isSuccessful() && accountKey.equals(resolveAccountKey(appContext))) {
                    syncFromServer(appContext, null);
                }
            }

            @Override
            public void onFailure(Call<AddressDto> call, Throwable t) { }
        });
    }

    private boolean canSync() {
        return SessionManager.isLoggedIn(appContext) && NetworkUtils.isOnline(appContext);
    }

    private static Long parseBackendId(String id) {
        if (id == null || id.trim().isEmpty()) return null;
        try {
            long val = Long.parseLong(id.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static AddressDto toDto(Address a) {
        AddressDto req = new AddressDto();
        if (a.label == Address.AddressLabel.OFFICE) {
            req.label = "WORK";
        } else if (a.label == Address.AddressLabel.OTHER) {
            req.label = "OTHER";
            req.customLabel = "Khác";
        } else {
            req.label = "HOME";
        }
        req.receiverName = a.receiverName != null && !a.receiverName.trim().isEmpty() ? a.receiverName.trim() : "Khách hàng";
        req.receiverPhone = a.phone != null && !a.phone.trim().isEmpty() ? a.phone.trim() : "0900000000";
        req.street = a.street != null && !a.street.trim().isEmpty() ? a.street.trim() : "-";
        req.ward = a.ward != null && !a.ward.trim().isEmpty() ? a.ward.trim() : "-";
        req.district = a.district != null && !a.district.trim().isEmpty() ? a.district.trim() : "-";
        req.province = a.city != null && !a.city.trim().isEmpty() ? a.city.trim() : "-";
        req.isDefault = a.isDefault;
        return req;
    }

    private static Address fromDto(AddressDto dto) {
        if (dto == null || dto.id == null) return null;
        Address.AddressLabel label = Address.AddressLabel.HOME;
        if (dto.label != null) {
            String raw = dto.label.trim().toUpperCase(Locale.ROOT);
            if ("WORK".equals(raw)) {
                label = Address.AddressLabel.OFFICE;
            } else {
                try {
                    label = Address.AddressLabel.valueOf(raw);
                } catch (IllegalArgumentException ignored) { }
            }
        }
        String street = dto.street != null && !dto.street.trim().isEmpty()
                ? dto.street.trim()
                : (dto.detail != null ? dto.detail.trim() : "");
        return new Address(
                String.valueOf(dto.id),
                dto.receiverName != null ? dto.receiverName : "",
                dto.receiverPhone != null ? dto.receiverPhone : "",
                street,
                dto.ward != null ? dto.ward : "",
                dto.district != null ? dto.district : "",
                dto.province != null ? dto.province : "",
                label,
                Boolean.TRUE.equals(dto.isDefault));
    }
    private void save() { JSONArray arr = new JSONArray(); try { for (Address a : addresses) { JSONObject o = new JSONObject(); o.put("id", a.id); o.put("name", a.receiverName); o.put("phone", a.phone); o.put("street", a.street); o.put("ward", a.ward); o.put("district", a.district); o.put("city", a.city); o.put("label", a.label.name()); o.put("default", a.isDefault); arr.put(o); } prefs.edit().putString(KEY, arr.toString()).apply(); } catch (Exception ignored) {} for (Listener l : listeners) l.onAddressesChanged(getAddresses()); }
    private List<Address> read() { List<Address> out = new ArrayList<>(); String raw = prefs.getString(KEY, null); if (raw == null || raw.isEmpty()) return out; try { JSONArray a = new JSONArray(raw); for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); out.add(new Address(o.optString("id"), o.optString("name"), o.optString("phone"), o.optString("street"), o.optString("ward"), o.optString("district"), o.optString("city"), Address.AddressLabel.valueOf(o.optString("label", "HOME")), o.optBoolean("default"))); } } catch (Exception ignored) {} return out; }
}
