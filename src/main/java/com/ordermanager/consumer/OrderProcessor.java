package com.ordermanager.consumer;

import com.ordermanager.inventory.StockManager;
import com.ordermanager.model.Order;
import com.ordermanager.model.OrderType;
import com.ordermanager.model.ProcessingResult;
import com.ordermanager.model.ProcessingStatus;
import com.ordermanager.strategy.ProcessingStrategy;
import com.ordermanager.strategy.PurchaseStrategy;
import com.ordermanager.strategy.ReturnStrategy;

import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Represents a task that processes a SINGLE order and returns a result.
 * This class is now a short-lived Callable, not a long-running Runnable.
 */
public class OrderProcessor implements Callable<ProcessingResult> {

    private final Order order;
    private final StockManager stockManager;
    private final Map<OrderType, ProcessingStrategy> strategies;

    public OrderProcessor(Order order, StockManager stockManager) {
        this.order = order;
        this.stockManager = stockManager;
        // Initialize the strategies
        this.strategies = Map.of(
            OrderType.PURCHASE, new PurchaseStrategy(),
            OrderType.RETURN, new ReturnStrategy()
        );
    }

    @Override
    public ProcessingResult call() {
        ProcessingStrategy strategy = strategies.get(order.type());

        if (strategy == null) {
            System.out.printf("WARN: No processing strategy found for order type %s for order %s.%n",
                order.type(), order.orderId());
            return new ProcessingResult(order, ProcessingStatus.FAILURE);
        }

        boolean success = strategy.process(order, stockManager);

        ProcessingStatus status = success ? ProcessingStatus.SUCCESS : ProcessingStatus.FAILURE;
        String logStatus = success ? "successfully processed" : "FAILED to process";

        System.out.printf(
            "INFO: Processor %s %s %s order %s for client %s.%n",
            Thread.currentThread().getName(),
            logStatus,
            order.type(),
            order.orderId(),
            order.clientId()
        );

        return new ProcessingResult(order, status);
    }
}
