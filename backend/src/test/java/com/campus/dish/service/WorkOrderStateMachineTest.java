package com.campus.dish.service;

import com.campus.dish.common.BusinessException;
import org.junit.jupiter.api.Test;

import static com.campus.dish.service.WorkOrderStateMachine.*;
import static org.junit.jupiter.api.Assertions.*;

class WorkOrderStateMachineTest {

    @Test
    void normalFlowShouldBeAllowed() {
        assertTrue(canTransit(PENDING, PROCESSING));
        assertTrue(canTransit(PROCESSING, RECTIFIED));
        assertTrue(canTransit(RECTIFIED, CONFIRMED));
        assertTrue(canTransit(CONFIRMED, CLOSED));
    }

    @Test
    void rejectShouldReturnToProcessing() {
        assertTrue(canTransit(RECTIFIED, PROCESSING));
    }

    @Test
    void anyOpenStateCanBeClosedButClosedIsTerminal() {
        assertTrue(canTransit(PENDING, CLOSED));
        assertTrue(canTransit(PROCESSING, CLOSED));
        assertTrue(canTransit(RECTIFIED, CLOSED));
        assertTrue(canTransit(CONFIRMED, CLOSED));
        assertTrue(nextStates(CLOSED).isEmpty());
        assertFalse(canTransit(CLOSED, PENDING));
        assertFalse(canTransit(CLOSED, PROCESSING));
    }

    @Test
    void skippingStepsShouldBeRejected() {
        assertFalse(canTransit(PENDING, RECTIFIED));
        assertFalse(canTransit(PENDING, CONFIRMED));
        assertFalse(canTransit(PROCESSING, CONFIRMED));
        assertFalse(canTransit(PROCESSING, PENDING));
    }

    @Test
    void assertCanTransitShouldThrowBusinessException() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> assertCanTransit(PENDING, CONFIRMED));
        assertTrue(ex.getMessage().contains("不允许"));
    }

    @Test
    void unknownStateShouldBeHandledSafely() {
        assertFalse(isKnownState("UNKNOWN"));
        assertFalse(canTransit("UNKNOWN", PROCESSING));
        assertFalse(canTransit(null, PROCESSING));
    }
}