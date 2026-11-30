package ch.dboeckli.springframeworkguru.kbe.inventory.services.listeners;

import ch.dboeckli.springframeworkguru.kbe.inventory.services.services.AllocationService;
import ch.guru.springframework.kbe.lib.dto.BeerOrderDto;
import ch.guru.springframework.kbe.lib.events.AllocateBeerOrderRequest;
import ch.guru.springframework.kbe.lib.events.AllocateBeerOrderResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AllocationListenerTest {

    private static final String RESULT_QUEUE = "allocate-order-result-test";

    @Mock
    AllocationService allocationService;

    @Mock
    JmsTemplate jmsTemplate;

    @InjectMocks
    AllocationListener allocationListener;

    @BeforeEach
    void setUp() {
        allocationListener.allocatOrderResultQueue = RESULT_QUEUE;
    }

    @Test
    void listen_marksPendingInventoryWhenOrderCannotBeFullyAllocated() {
        BeerOrderDto beerOrder = BeerOrderDto.builder().id(UUID.randomUUID()).build();
        AllocateBeerOrderRequest request = AllocateBeerOrderRequest.builder().beerOrder(beerOrder).build();
        given(allocationService.allocateOrder(beerOrder)).willReturn(false);

        allocationListener.listen(request);

        AllocateBeerOrderResult result = captureResult();
        assertTrue(result.getPendingInventory());
        assertFalse(result.getAllocationError());
        assertEquals(beerOrder, result.getBeerOrderDto());
    }

    @Test
    void listen_marksNoPendingInventoryWhenOrderIsFullyAllocated() {
        BeerOrderDto beerOrder = BeerOrderDto.builder().id(UUID.randomUUID()).build();
        AllocateBeerOrderRequest request = AllocateBeerOrderRequest.builder().beerOrder(beerOrder).build();
        given(allocationService.allocateOrder(beerOrder)).willReturn(true);

        allocationListener.listen(request);

        AllocateBeerOrderResult result = captureResult();
        assertFalse(result.getPendingInventory());
        assertFalse(result.getAllocationError());
    }

    private AllocateBeerOrderResult captureResult() {
        ArgumentCaptor<AllocateBeerOrderResult> captor = ArgumentCaptor.forClass(AllocateBeerOrderResult.class);
        verify(jmsTemplate).convertAndSend(eq(RESULT_QUEUE), captor.capture());
        return captor.getValue();
    }

}
