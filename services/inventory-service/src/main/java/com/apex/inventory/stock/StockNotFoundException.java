package com.apex.inventory.stock;
import java.util.UUID;
public class StockNotFoundException extends RuntimeException { public StockNotFoundException(UUID id){super("Active product not found: "+id);} }
