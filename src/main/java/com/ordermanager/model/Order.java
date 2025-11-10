package com.ordermanager.model;

/**
 * Represents a customer order. This is an immutable data carrier class.
 * Using a record for conciseness and immutability.
 *
 * @param orderId   A unique identifier for the order.
 * @param clientId  The ID of the client placing the order.
 * @param productId The ID of the product being ordered.
 * @param quantity  The amount of the product being ordered.
 */
public record Order(String orderId, String clientId, String productId, int quantity, OrderType type) {
}
