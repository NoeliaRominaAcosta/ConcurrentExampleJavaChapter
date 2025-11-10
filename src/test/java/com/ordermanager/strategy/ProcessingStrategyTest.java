package com.ordermanager.strategy;

import com.ordermanager.inventory.StockManager;
import com.ordermanager.model.Order;
import com.ordermanager.model.OrderType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Processing Strategy Unit Tests")
class ProcessingStrategyTest {

    @Mock
    private StockManager mockStockManager;

    private ProcessingStrategy purchaseStrategy;
    private ProcessingStrategy returnStrategy;

    @BeforeEach
    void setUp() {
        purchaseStrategy = new PurchaseStrategy();
        returnStrategy = new ReturnStrategy();
    }

    @Test
    @DisplayName("PurchaseStrategy should succeed when stock is sufficient")
    void purchaseStrategy_shouldSucceed_whenStockIsSufficient() {
        // Arrange
        Order order = new Order("1", "C1", "P101", 5, OrderType.PURCHASE);
        when(mockStockManager.decreaseStock("P101", 5)).thenReturn(true);

        // Act
        boolean result = purchaseStrategy.process(order, mockStockManager);

        // Assert
        assertTrue(result, "Processing should succeed");
        verify(mockStockManager, times(1)).decreaseStock("P101", 5);
        verify(mockStockManager, never()).increaseStock(anyString(), anyInt());
    }

    @Test
    @DisplayName("PurchaseStrategy should fail when stock is insufficient")
    void purchaseStrategy_shouldFail_whenStockIsInsufficient() {
        // Arrange
        Order order = new Order("2", "C2", "P102", 10, OrderType.PURCHASE);
        when(mockStockManager.decreaseStock("P102", 10)).thenReturn(false);

        // Act
        boolean result = purchaseStrategy.process(order, mockStockManager);

        // Assert
        assertFalse(result, "Processing should fail");
        verify(mockStockManager, times(1)).decreaseStock("P102", 10);
    }

    @Test
    @DisplayName("ReturnStrategy should always succeed")
    void returnStrategy_shouldAlwaysSucceed() {
        // Arrange
        Order order = new Order("3", "C3", "P101", 2, OrderType.RETURN);
        when(mockStockManager.increaseStock("P101", 2)).thenReturn(true);

        // Act
        boolean result = returnStrategy.process(order, mockStockManager);

        // Assert
        assertTrue(result, "Return processing should always succeed");
        verify(mockStockManager, times(1)).increaseStock("P101", 2);
        verify(mockStockManager, never()).decreaseStock(anyString(), anyInt());
    }
}
