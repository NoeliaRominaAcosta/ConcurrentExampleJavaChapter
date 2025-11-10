package com.ordermanager.strategy;

import com.ordermanager.inventory.StockManager;
import com.ordermanager.model.Order;

/**
 * Strategy for processing a purchase order. It attempts to decrease the stock.
 */
public class PurchaseStrategy implements ProcessingStrategy {

    @Override
    public boolean process(Order order, StockManager stockManager) {
        return stockManager.decreaseStock(order.productId(), order.quantity());
    }
}
