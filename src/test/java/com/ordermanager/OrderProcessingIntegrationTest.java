package com.ordermanager;

import com.ordermanager.consumer.OrderProcessor;
import com.ordermanager.inventory.StockManager;
import com.ordermanager.model.Order;
import com.ordermanager.model.OrderType;
import com.ordermanager.model.ProcessingResult;
import com.ordermanager.model.ProcessingStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Order Processing Integration Tests")
public class OrderProcessingIntegrationTest {

    private StockManager stockManager;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        stockManager = new StockManager();
        // Use a larger thread pool for more concurrency
        executor = Executors.newFixedThreadPool(10);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    @Timeout(10)
    @DisplayName("Should handle concurrent purchases and returns correctly")
    void shouldHandleConcurrentPurchasesAndReturnsCorrectly() throws InterruptedException {
        // Arrange
        int initialStock = 1000;
        int purchaseTasks = 200;
        int returnTasks = 100;

        stockManager.addProduct("P201", "Test Product", initialStock);

        List<Callable<ProcessingResult>> tasks = new ArrayList<>();

        // Create purchase tasks
        IntStream.range(0, purchaseTasks).forEach(i ->
            tasks.add(new OrderProcessor(
                new Order(String.valueOf(i), "C" + i, "P201", 1, OrderType.PURCHASE),
                stockManager
            ))
        );

        // Create return tasks
        IntStream.range(0, returnTasks).forEach(i ->
            tasks.add(new OrderProcessor(
                new Order(String.valueOf(i + purchaseTasks), "R" + i, "P201", 1, OrderType.RETURN),
                stockManager
            ))
        );

        // Act: Invoke all tasks and wait for them to complete
        List<Future<ProcessingResult>> futures = executor.invokeAll(tasks);

        // Assert
        long successfulPurchases = futures.stream()
            .map(this::getFutureResult)
            .filter(r -> r != null && r.order().type() == OrderType.PURCHASE && r.status() == ProcessingStatus.SUCCESS)
            .count();

        long successfulReturns = futures.stream()
            .map(this::getFutureResult)
            .filter(r -> r != null && r.order().type() == OrderType.RETURN && r.status() == ProcessingStatus.SUCCESS)
            .count();

        // All returns should succeed
        assertEquals(returnTasks, successfulReturns);

        // The final stock should be initial - successful purchases + successful returns
        int expectedStock = initialStock - (int) successfulPurchases + (int) successfulReturns;
        assertEquals(expectedStock, stockManager.getStockForProduct("P201"));
    }

    private ProcessingResult getFutureResult(Future<ProcessingResult> future) {
        try {
            return future.get();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
    }
}
