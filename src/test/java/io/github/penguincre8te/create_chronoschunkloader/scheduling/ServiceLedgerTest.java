package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServiceLedgerTest {
    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3);

    @Test
    void chargesOnlyActualServiceAndSharesEntitlementPerOwner() {
        ServiceLedger ledger = new ServiceLedger(100);
        for (int i = 0; i < 10; i++) ledger.account(true, Set.of(A, B), Set.of(A));
        assertEquals(-5, ledger.balance(A));
        assertEquals(5, ledger.balance(B));
        ledger.account(true, Set.of(A, B), Set.of());
        assertEquals(5, ledger.balance(B));
        ledger.account(true, Set.of(A, B), Set.of(A, B));
        assertEquals(-5, ledger.balance(A));
        assertEquals(5, ledger.balance(B));
    }

    @Test
    void offlineFreezesAndIneligibleOwnersDoNotAccumulateCredit() {
        ServiceLedger ledger = new ServiceLedger(100);
        ledger.account(true, Set.of(A, B), Set.of(A));
        Map<UUID, Double> before = ledger.snapshot();
        ledger.account(false, Set.of(), Set.of());
        assertEquals(before, ledger.snapshot());
        ledger.account(true, Set.of(A, C), Set.of(A));
        assertFalse(ledger.snapshot().containsKey(B));
        assertEquals(0.5, ledger.balance(C));
    }

    @Test
    void snapshotsAreIndependentValidatedAndBounded() {
        ServiceLedger ledger = new ServiceLedger(2);
        for (int i = 0; i < 20; i++) ledger.account(true, Set.of(A, B), Set.of(A));
        assertEquals(-2, ledger.balance(A));
        assertEquals(2, ledger.balance(B));
        var snapshot = ledger.snapshot();
        ServiceLedger restored = new ServiceLedger(2);
        restored.restore(snapshot);
        ledger.account(true, Set.of(A, B), Set.of(B));
        assertEquals(2, restored.balance(B));
        assertThrows(IllegalArgumentException.class, () -> restored.restore(Map.of(A, Double.NaN)));
        assertEquals(snapshot, restored.snapshot());
        assertThrows(IllegalArgumentException.class, () -> restored.account(true, Set.of(A), Set.of(B)));
    }
}
