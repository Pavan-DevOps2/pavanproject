package com.hospital.management.service;

import com.hospital.management.entity.IdSequence;
import com.hospital.management.repository.IdSequenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdSequenceServiceTest {

    @Mock
    private IdSequenceRepository repository;

    @Mock
    private PlatformTransactionManager transactionManager;

    private IdSequenceService service;

    @BeforeEach
    void setUp() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
            .thenReturn(new SimpleTransactionStatus());
        service = new IdSequenceService(repository, transactionManager);
    }

    @Test
    void seedsSequenceAboveExistingFloorAndIncrementsAtomically() {
        when(repository.findForUpdate("PMRN:20261207")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(IdSequence.class))).thenAnswer(inv -> inv.getArgument(0));

        long first = service.nextSequence("PMRN:20261207", () -> 42L);
        assertEquals(43L, first);

        IdSequence stored = new IdSequence("PMRN:20261207", 43L);
        when(repository.findForUpdate("PMRN:20261207")).thenReturn(Optional.of(stored));

        long second = service.nextSequence("PMRN:20261207", () -> 10L);
        assertEquals(44L, second);
        assertEquals(44L, stored.getNextVal());
    }

    @Test
    void retriesCleanlyWhenConcurrentTransactionInitializesSequenceFirst() {
        IdSequence concurrentRow = new IdSequence("OPID:20261207", 5L);
        when(repository.findForUpdate("OPID:20261207"))
            .thenReturn(Optional.empty())
            .thenReturn(Optional.of(concurrentRow));
        when(repository.saveAndFlush(any(IdSequence.class)))
            .thenThrow(new DataIntegrityViolationException("Duplicate seq_key"))
            .thenAnswer(inv -> inv.getArgument(0));

        long allocated = service.nextSequence("OPID:20261207", () -> 5L);
        assertEquals(6L, allocated);
        verify(repository, times(2)).findForUpdate("OPID:20261207");
    }
}
