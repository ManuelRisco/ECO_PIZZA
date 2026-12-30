package com.ecopizza.inventory.application.port.out;

import java.util.Map;
import java.util.Optional;

public interface InventoryUserLookupPort {

    record CustomerContact(String displayName, String email) {}

    Map<Integer, String> findAllUserDisplayNames();

    Optional<String> findUserDisplayName(Integer userId);

    Map<Integer, CustomerContact> findAllCustomerContacts();
}
