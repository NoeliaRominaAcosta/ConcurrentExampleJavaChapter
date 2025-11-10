package com.ordermanager.producer;

import com.ordermanager.model.Order;

import java.util.concurrent.BlockingQueue;

/**
 * Represents a "Client" task that generates and submits an order to the central queue.
 * This is the "Producer" in the Producer-Consumer pattern.
 * This is a short-lived task.
 */
public class OrderProducer implements Runnable {

    private final BlockingQueue<Order> orderQueue;
    private final Order order;

    public OrderProducer(BlockingQueue<Order> orderQueue, Order order) {
        this.orderQueue = orderQueue;
        this.order = order;
    }

    @Override
    public void run() {
        try {
            // Simulate some work to generate the order
            Thread.sleep(50);
            orderQueue.put(order); // Place the order on the queue, blocking if full
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Producer task for order " + order.orderId() + " was interrupted.");
        }
    }
}