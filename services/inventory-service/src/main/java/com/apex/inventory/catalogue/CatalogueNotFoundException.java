package com.apex.inventory.catalogue;

import java.util.UUID;

public class CatalogueNotFoundException extends RuntimeException {
    public CatalogueNotFoundException(String type, UUID id) { super(type + " not found: " + id); }
}
