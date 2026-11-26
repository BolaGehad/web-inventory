package com.apex.inventory.stock;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class StockRulesTest {
 @Test void convertsInboundAndOutboundPositiveAmountsAndKeepsAdjustmentDelta(){assertEquals(new BigDecimal("3.000"),StockRules.delta(MovementType.STOCK_IN,new BigDecimal("3.000")));assertEquals(new BigDecimal("-3.000"),StockRules.delta(MovementType.STOCK_OUT,new BigDecimal("3.000")));assertEquals(new BigDecimal("-1.250"),StockRules.delta(MovementType.ADJUSTMENT,new BigDecimal("-1.250")));}
 @Test void rejectsZeroWrongDirectionAndExcessPrecision(){assertThrows(IllegalArgumentException.class,()->StockRules.delta(MovementType.STOCK_IN,BigDecimal.ZERO));assertThrows(IllegalArgumentException.class,()->StockRules.delta(MovementType.STOCK_OUT,new BigDecimal("-1")));assertThrows(IllegalArgumentException.class,()->StockRules.delta(MovementType.ADJUSTMENT,new BigDecimal("0.0001")));}
 @Test void preventsNegativeOrUnrepresentableQuantity(){assertEquals(new BigDecimal("2.000"),StockRules.after(new BigDecimal("1.000"),new BigDecimal("1.000")));assertThrows(InsufficientStockException.class,()->StockRules.after(new BigDecimal("1.000"),new BigDecimal("-1.001")));assertThrows(IllegalArgumentException.class,()->StockRules.after(new BigDecimal("99999999999.999"),new BigDecimal("0.001")));}
 @Test void classifiesThresholdAndRequiresAdjustmentReason(){assertEquals("OUT_OF_STOCK",StockRules.threshold(BigDecimal.ZERO,new BigDecimal("5")));assertEquals("LOW_STOCK",StockRules.threshold(new BigDecimal("5"),new BigDecimal("5")));assertEquals("IN_STOCK",StockRules.threshold(new BigDecimal("6"),new BigDecimal("5")));assertThrows(IllegalArgumentException.class,()->StockRules.reason(" ",MovementType.ADJUSTMENT));assertEquals("counted",StockRules.reason(" counted ",MovementType.ADJUSTMENT));}
}
