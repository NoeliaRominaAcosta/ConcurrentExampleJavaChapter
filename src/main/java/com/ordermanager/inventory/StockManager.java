package com.ordermanager.inventory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Manages the product inventory in a thread-safe manner.
 *
 * Concurrency Strategy:
 * 1.  **Thread-Safe Collections**: Uses {@link ConcurrentHashMap} to store stock data.
 *     This allows for high-concurrency reads and simple atomic operations without explicit locking.
 * 2.  **Exclusion Mutua (Locking)**: Uses a {@link ReentrantLock} for the compound "check-then-act"
 *     operation in {@code processStockUpdate}. This is a critical section that must be atomic
 *     to prevent race conditions where two threads might check the stock simultaneously,
 *     both see sufficient inventory, and then both deduct, leading to a negative stock count.
 */
public class StockManager {

    private final Map<String, String> productNames = new ConcurrentHashMap<>();
    private final Map<String, Integer> stock = new ConcurrentHashMap<>();
    private final ReentrantLock stockUpdateLock = new ReentrantLock();

    /**
     * Adds a new product to the inventory.
     */
    public void addProduct(String productId, String name, int initialQuantity) {
        productNames.put(productId, name);
        stock.put(productId, initialQuantity);
    }

    /**
     * Attempts to decrease the stock for a given product.
     * This is a critical section and must be executed atomically.
     *
     * @param productId The product to update.
     * @param quantity  The quantity to deduct.
     * @return {@code true} if the stock was sufficient and the update was successful, {@code false} otherwise.
     */
    public boolean decreaseStock(String productId, int quantity) {
        stockUpdateLock.lock(); // Acquire the lock to ensure exclusive access
        try {
            int currentStock = stock.getOrDefault(productId, 0);
            if (currentStock >= quantity) {
                // Simulate some processing time to make race conditions more likely without locks
                Thread.sleep(10);
                stock.put(productId, currentStock - quantity);
                return true; // Stock updated successfully
            }
            return false; // Insufficient stock
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            stockUpdateLock.unlock(); // Always release the lock in a finally block
        }
    }

    /**
     * Increases the stock for a given product (e.g., for a return).
     * This is also a critical section.
     *
     * @param productId The product to update.
     * @param quantity  The quantity to add.
     * @return {@code true} always, as returns are always accepted.
     */
    public boolean increaseStock(String productId, int quantity) {
        stockUpdateLock.lock(); // Acquire the lock to ensure exclusive access
        try {
            stock.compute(productId, (key, currentStock) -> (currentStock == null) ? quantity : currentStock + quantity);
            return true;
        } finally {
            stockUpdateLock.unlock(); // Always release the lock
        }
    }

    /**
     * Prints the final state of the inventory.
     */
    public void printStockStatus() {
        System.out.println("\n--- Final Stock Status ---");
        stock.forEach((productId, quantity) -> {
            String productName = productNames.get(productId);
            System.out.printf("Product: [%s] %s, Final Quantity: %d%n", productId, productName, quantity);
        });
        System.out.println("--------------------------\n");
    }

    /**
     * Returns the current stock for a given product.
     * @param productId The ID of the product to check.
     * @return The current stock quantity.
     */
    public int getStockForProduct(String productId) {
        return stock.getOrDefault(productId, 0);
    }
}
