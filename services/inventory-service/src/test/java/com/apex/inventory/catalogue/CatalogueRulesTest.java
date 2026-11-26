package com.apex.inventory.catalogue;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CatalogueRulesTest {
 @Test void trimsNamesAndNormalizesSku(){assertEquals("Dry goods",CatalogueRules.name(" Dry goods ","Category",120));assertEquals("FLOUR-001",CatalogueRules.sku(" flour-001 "));}
 @Test void rejectsBlankOrOversizedNamesAndSku(){assertThrows(IllegalArgumentException.class,()->CatalogueRules.name("  ","Product",180));assertThrows(IllegalArgumentException.class,()->CatalogueRules.sku("x".repeat(81)));}
 @Test void validatesPriceScaleRangeAndPrecision(){assertEquals(new BigDecimal("12.30"),CatalogueRules.price(new BigDecimal("12.30")));assertThrows(IllegalArgumentException.class,()->CatalogueRules.price(new BigDecimal("-1.00")));assertThrows(IllegalArgumentException.class,()->CatalogueRules.price(new BigDecimal("1.001")));assertThrows(IllegalArgumentException.class,()->CatalogueRules.price(new BigDecimal("1000000000000.00")));}
 @Test void validatesOptionalMinimumQuantity(){assertNull(CatalogueRules.minimumQuantity(null));assertEquals(new BigDecimal("5.250"),CatalogueRules.minimumQuantity(new BigDecimal("5.250")));assertThrows(IllegalArgumentException.class,()->CatalogueRules.minimumQuantity(new BigDecimal("-0.001")));assertThrows(IllegalArgumentException.class,()->CatalogueRules.minimumQuantity(new BigDecimal("1.0001")));}
 @Test void normalizesOptionalTextAndRequiresIdentifiers(){assertNull(CatalogueRules.optionalText("  ",4000));assertEquals("description",CatalogueRules.optionalText(" description ",4000));assertThrows(IllegalArgumentException.class,()->CatalogueRules.id(null,"Category"));assertNotNull(CatalogueRules.id(UUID.randomUUID(),"Category"));}
}
