package com.hospital.management.service;

import com.hospital.management.entity.IdSequence;
import com.hospital.management.repository.IdSequenceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Allocates monotonically increasing sequence values inside an independent
 * REQUIRES_NEW pessimistic-locked transaction so concurrent users across
 * threads or backend instances never generate duplicate PMRN/OPID/IPID codes.
 */
@Service
public class IdSequenceService {

    private final IdSequenceRepository repository;
    private final TransactionTemplate requiresNewTx;

    public IdSequenceService(
        IdSequenceRepository repository,
        PlatformTransactionManager transactionManager
    ) {
        this.repository = repository;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public long nextSequence(String seqKey, LongSupplier existingFloorSupplier) {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                Long allocated = requiresNewTx.execute(status -> {
                    IdSequence seq = repository.findForUpdate(seqKey).orElse(null);
                    if (seq == null) {
                        long floor = existingFloorSupplier != null ? existingFloorSupplier.getAsLong() : 0L;
                        long start = Math.max(0L, floor) + 1L;
                        repository.saveAndFlush(new IdSequence(seqKey, start));
                        return start;
                    }
                    long next = seq.getNextVal() + 1L;
                    seq.setNextVal(next);
                    repository.saveAndFlush(seq);
                    return next;
                });
                if (allocated != null) {
                    return allocated;
                }
            } catch (DataIntegrityViolationException concurrentInit) {
                // Another concurrent transaction initialized seqKey first; retry under row lock.
            }
        }
        throw new IllegalStateException("Failed to allocate unique sequence for key: " + seqKey);
    }

    /**
     * Thread-safe, multi-instance-safe daily prefixed code generator (e.g., MED-202612110001).
     */
    public String nextDailyCode(
        String fullPrefix,
        Supplier<Optional<String>> maxCodeSupplier,
        Predicate<String> existsCheck,
        int padDigits
    ) {
        String fmt = "%0" + Math.max(1, padDigits) + "d";
        long serial = nextSequence("CODE:" + fullPrefix, () -> {
            Optional<String> maxCode = maxCodeSupplier != null ? maxCodeSupplier.get() : Optional.empty();
            if (maxCode.isPresent() && maxCode.get().startsWith(fullPrefix)) {
                try {
                    return Long.parseLong(maxCode.get().substring(fullPrefix.length()));
                } catch (NumberFormatException ignored) {
                    return 0L;
                }
            }
            return 0L;
        });
        String candidate = fullPrefix + String.format(fmt, serial);
        while (existsCheck != null && existsCheck.test(candidate)) {
            serial = nextSequence("CODE:" + fullPrefix, () -> 0L);
            candidate = fullPrefix + String.format(fmt, serial);
        }
        return candidate;
    }
}
