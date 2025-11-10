package com.ordermanager.strategy;

import com.ordermanager.inventory.StockManager;
import com.ordermanager.model.Order;

/**
 * Strategy for processing a return order. It increases the stock.
 */
public class ReturnStrategy implements ProcessingStrategy {

    @Override
    public boolean process(Order order, StockManager stockManager) {
        return stockManager.increaseStock(order.productId(), order.quantity());
    }
}
