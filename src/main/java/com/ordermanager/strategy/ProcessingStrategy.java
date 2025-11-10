package com.ordermanager.strategy;

import com.ordermanager.inventory.StockManager;
import com.ordermanager.model.Order;

/**
 * Defines the contract for a strategy that processes an order.
 * This is the core of the Strategy design pattern.
 */
public interface ProcessingStrategy {

    /**
     * Executes the processing logic for a given order.
     *
     * @param order        The order to be processed.
     * @param stockManager The inventory manager to be updated.
     * @return {@code true} if the processing was successful, {@code false} otherwise.
     */
    boolean process(Order order, StockManager stockManager);
}
