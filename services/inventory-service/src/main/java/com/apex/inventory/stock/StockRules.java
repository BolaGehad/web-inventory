package com.apex.inventory.stock;

import java.math.BigDecimal;

final class StockRules {
 private StockRules() {}
 static BigDecimal delta(MovementType type,BigDecimal quantity) {
  if(type==null || quantity==null) throw new IllegalArgumentException("Movement type and quantity are required");
  if(quantity.signum()==0 || quantity.scale()>3 || quantity.precision()>14) throw new IllegalArgumentException("Quantity must be non-zero with at most three decimal places");
  return switch(type) {
   case STOCK_IN -> { if(quantity.signum()<0) throw new IllegalArgumentException("Stock-in quantity must be positive"); yield quantity; }
   case STOCK_OUT -> { if(quantity.signum()<0) throw new IllegalArgumentException("Stock-out quantity must be positive"); yield quantity.negate(); }
   case ADJUSTMENT -> quantity;
  };
 }
 static BigDecimal after(BigDecimal before,BigDecimal delta) {
  BigDecimal result=before.add(delta);
  if(result.signum()<0) throw new InsufficientStockException("The movement would make branch stock negative");
  if(result.precision()>14 || result.scale()>3) throw new IllegalArgumentException("Resulting quantity exceeds inventory precision");
  return result;
 }
 static String threshold(BigDecimal quantity,BigDecimal minimum) {
  if(quantity.signum()==0) return "OUT_OF_STOCK";
  if(quantity.compareTo(minimum)<=0) return "LOW_STOCK";
  return "IN_STOCK";
 }
 static String reference(String value) { return optional(value,"Reference",120); }
 static String reason(String value,MovementType type) {
  String result=optional(value,"Reason",2000);
  if(type==MovementType.ADJUSTMENT && result==null) throw new IllegalArgumentException("A reason is required for stock adjustments");
  return result;
 }
 private static String optional(String value,String label,int max) { if(value==null) return null; String result=value.trim(); if(result.length()>max) throw new IllegalArgumentException(label+" must be at most "+max+" characters"); return result.isEmpty()?null:result; }
}
