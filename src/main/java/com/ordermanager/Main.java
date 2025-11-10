package com.ordermanager;

import com.ordermanager.consumer.OrderProcessor;
import com.ordermanager.inventory.StockManager;
import com.ordermanager.model.Order;
import com.ordermanager.model.OrderType;
import com.ordermanager.model.ProcessingResult;
import com.ordermanager.model.ProcessingStatus;
import com.ordermanager.producer.OrderProducer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class Main {

    private static final int PROCESSOR_THREADS = 4;
    private static final AtomicInteger orderIdGenerator = new AtomicInteger(0);

    public static void main(String[] args) throws InterruptedException {
        System.out.println("--- Initializing Online Order Processing System ---");

        StockManager stockManager = new StockManager();
        BlockingQueue<Order> orderQueue = new LinkedBlockingQueue<>(20);
        initializeInventory(stockManager);
        List<Order> clientOrders = defineClientOrders();

        ExecutorService clientExecutor = Executors.newCachedThreadPool();
        ExecutorService processorExecutor = Executors.newFixedThreadPool(PROCESSOR_THREADS);

        // --- 1. Start Producers ---
        // Producers place orders on the queue and finish.
        submitClientOrders(clientExecutor, orderQueue, clientOrders);
        clientExecutor.shutdown();
        clientExecutor.awaitTermination(1, TimeUnit.MINUTES);
        System.out.printf("%nINFO: All %d client orders have been placed in the queue.%n%n", clientOrders.size());

        // --- 2. Dispatch and Process Orders ---
        // The main thread will now act as a dispatcher.
        // It takes orders from the queue and submits them to the processor pool.
        List<Future<ProcessingResult>> processingFutures = new ArrayList<>();
        while (!orderQueue.isEmpty() || !clientExecutor.isTerminated()) {
            Order order = orderQueue.poll(100, TimeUnit.MILLISECONDS); // Wait a bit for any remaining orders
            if (order != null) {
                Callable<ProcessingResult> task = new OrderProcessor(order, stockManager);
                Future<ProcessingResult> future = processorExecutor.submit(task);
                processingFutures.add(future);
            }
        }

        // --- 3. Shutdown and Generate Report ---
        processorExecutor.shutdown();
        processorExecutor.awaitTermination(1, TimeUnit.MINUTES);

        generateFinalReport(processingFutures, stockManager);

        System.out.println("--- System Shutdown Complete ---");
    }

    private static void submitClientOrders(ExecutorService clientExecutor, BlockingQueue<Order> orderQueue, List<Order> clientOrders) {
        for (Order order : clientOrders) {
            clientExecutor.submit(new OrderProducer(orderQueue, order));
        }
    }

    private static void generateFinalReport(List<Future<ProcessingResult>> futures, StockManager stockManager) {
        System.out.println("\n--- Generating Final Report ---");
        List<ProcessingResult> results = futures.stream().map(f -> {
            try {
                return f.get();
            } catch (InterruptedException | ExecutionException e) {
                System.err.println("ERROR: Could not retrieve processing result. " + e.getMessage());
                return null;
            }
        }).collect(Collectors.toList());

        long successfulOrders = results.stream().filter(r -> r != null && r.status() == ProcessingStatus.SUCCESS).count();
        List<ProcessingResult> failedOrders = results.stream().filter(r -> r != null && r.status() == ProcessingStatus.FAILURE).toList();

        System.out.printf("Total Orders Processed: %d%n", results.size());
        System.out.printf("  - Successful: %d%n", successfulOrders);
        System.out.printf("  - Failed: %d%n", failedOrders.size());

        if (!failedOrders.isEmpty()) {
            System.out.println("\n--- Failed Order Details ---");
            failedOrders.forEach(result -> {
                Order order = result.order();
                System.out.printf("  - Order ID: %s, Client: %s, Product: %s, Qty: %d, Type: %s%n",
                    order.orderId(), order.clientId(), order.productId(), order.quantity(), order.type());
            });
        }

        stockManager.printStockStatus();
    }

    private static void initializeInventory(StockManager stockManager) {
        System.out.println("--- Initializing Stock ---");
        stockManager.addProduct("P101", "Laptop Gamer", 10);
        stockManager.addProduct("P102", "Monitor 4K", 25);
        stockManager.addProduct("P103", "Teclado Mecánico", 50);
        System.out.println("--------------------------\n");
    }

    private static List<Order> defineClientOrders() {
        System.out.println("--- Defining Client Orders ---");
        List<Order> orders = List.of(
            new Order(String.valueOf(orderIdGenerator.incrementAndGet()), "C1", "P101", 2, OrderType.PURCHASE),
            new Order(String.valueOf(orderIdGenerator.incrementAndGet()), "C2", "P102", 10, OrderType.PURCHASE),
            new Order(String.valueOf(orderIdGenerator.incrementAndGet()), "C3", "P101", 5, OrderType.PURCHASE),
            new Order(String.valueOf(orderIdGenerator.incrementAndGet()), "C4", "P103", 1, OrderType.PURCHASE),
            new Order(String.valueOf(orderIdGenerator.incrementAndGet()), "C5", "P101", 4, OrderType.PURCHASE), // This should fail
            new Order(String.valueOf(orderIdGenerator.incrementAndGet()), "C6", "P102", 3, OrderType.PURCHASE),
            new Order(String.valueOf(orderIdGenerator.incrementAndGet()), "C7", "P103", 20, OrderType.PURCHASE)
        );
        orders.forEach(o -> System.out.printf(
            "Order defined for Client %s: %s %d units of Product %s%n", o.clientId(), o.type(), o.quantity(), o.productId()
        ));
        System.out.println("----------------------------\n");
        return orders;
    }
}