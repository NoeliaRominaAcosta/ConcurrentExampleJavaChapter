package com.ordermanager.model;

/**
 * A data carrier that holds the result of processing a single order.
 *
 * @param order  The original order that was processed.
 * @param status The final status of the processing attempt.
 */
public record ProcessingResult(Order order, ProcessingStatus status) {
}
