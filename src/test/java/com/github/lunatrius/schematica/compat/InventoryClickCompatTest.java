package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.junit.Test;
import static org.junit.Assert.*;

public class InventoryClickCompatTest {
    public static boolean allowClicks;

    public static final class FakeInvTweaks {
        static FakeInvTweaks instance;
        private boolean sortKeyEnabled;
        private int storedFocusedSlot;

        public static FakeInvTweaks getInstance() {
            return instance;
        }
    }

    private static Field guard() throws Exception {
        return InventoryClickCompatTest.class.getField("allowClicks");
    }

    private static InventoryClickCompat.InvTweaksGuard invTweaksGuard() throws Exception {
        Method getInstance = FakeInvTweaks.class.getMethod("getInstance");
        Field sortKeyEnabled = FakeInvTweaks.class.getDeclaredField("sortKeyEnabled");
        Field storedFocusedSlot = FakeInvTweaks.class.getDeclaredField("storedFocusedSlot");
        sortKeyEnabled.setAccessible(true);
        storedFocusedSlot.setAccessible(true);
        return new InventoryClickCompat.InvTweaksGuard(getInstance, sortKeyEnabled, storedFocusedSlot);
    }

    @Test public void enablesPredictionAndRestoresDisabledGuard() throws Exception {
        allowClicks = false;
        Object result = new Object();
        assertSame(result, InventoryClickCompat.withGuard(guard(), () -> {
            assertTrue(allowClicks);
            return result;
        }));
        assertFalse(allowClicks);
    }

    @Test public void preservesAlreadyEnabledAndNestedClicks() throws Exception {
        Field guard = guard();
        allowClicks = true;
        InventoryClickCompat.withGuard(guard, () -> InventoryClickCompat.withGuard(guard, () -> true));
        assertTrue(allowClicks);
        allowClicks = false;
        InventoryClickCompat.withGuard(guard, () -> {
            InventoryClickCompat.withGuard(guard, () -> true);
            assertTrue(allowClicks);
            return true;
        });
        assertFalse(allowClicks);
    }

    @Test public void restoresGuardWhenNativeClickThrows() throws Exception {
        allowClicks = false;
        Field guard = guard();
        RuntimeException failure = new RuntimeException("rejected click");
        assertSame(failure, assertThrows(RuntimeException.class,
            () -> InventoryClickCompat.withGuard(guard, () -> { throw failure; })));
        assertFalse(allowClicks);
    }

    @Test public void absenceDoesNotChangeNativeClickResult() {
        assertEquals(Integer.valueOf(7), InventoryClickCompat.withGuard(null, () -> 7));
        assertEquals(Integer.valueOf(9), InventoryClickCompat.withInvTweaksGuard(null, () -> 9));
    }

    @Test public void pausesInvTweaksSortKeyAndResetsFocusedSlot() throws Exception {
        FakeInvTweaks fake = new FakeInvTweaks();
        fake.sortKeyEnabled = true;
        fake.storedFocusedSlot = 30;
        FakeInvTweaks.instance = fake;
        InventoryClickCompat.InvTweaksGuard guard = invTweaksGuard();

        Object result = new Object();
        assertSame(result, InventoryClickCompat.withInvTweaksGuard(guard, () -> {
            assertFalse(fake.sortKeyEnabled);
            return result;
        }));
        assertTrue(fake.sortKeyEnabled);
        assertEquals(-1, fake.storedFocusedSlot);
    }

    @Test public void restoresInvTweaksStateWhenActionThrows() throws Exception {
        FakeInvTweaks fake = new FakeInvTweaks();
        fake.sortKeyEnabled = true;
        fake.storedFocusedSlot = 28;
        FakeInvTweaks.instance = fake;
        InventoryClickCompat.InvTweaksGuard guard = invTweaksGuard();

        RuntimeException failure = new RuntimeException("failed swap");
        assertSame(failure, assertThrows(RuntimeException.class,
            () -> InventoryClickCompat.withInvTweaksGuard(guard, () -> { throw failure; })));
        assertTrue(fake.sortKeyEnabled);
        assertEquals(-1, fake.storedFocusedSlot);
    }

    @Test public void skipsInvTweaksGuardWhenInstanceIsNull() throws Exception {
        FakeInvTweaks.instance = null;
        InventoryClickCompat.InvTweaksGuard guard = invTweaksGuard();
        assertEquals("ok", InventoryClickCompat.withInvTweaksGuard(guard, () -> "ok"));
    }
}
