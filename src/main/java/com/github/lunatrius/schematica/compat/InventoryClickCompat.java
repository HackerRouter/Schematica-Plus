package com.github.lunatrius.schematica.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Supplier;

import com.github.lunatrius.schematica.reference.Reference;

public final class InventoryClickCompat {
    private static final Field BOGO_GUARD = findGuard();
    private static final InvTweaksGuard INV_TWEAKS_GUARD = findInvTweaksGuard();

    private InventoryClickCompat() {}

    static final class InvTweaksGuard {
        final Method getInstance;
        final Field sortKeyEnabled;
        final Field storedFocusedSlot;

        InvTweaksGuard(Method getInstance, Field sortKeyEnabled, Field storedFocusedSlot) {
            this.getInstance = getInstance;
            this.sortKeyEnabled = sortKeyEnabled;
            this.storedFocusedSlot = storedFocusedSlot;
        }
    }

    private static Field findGuard() {
        try {
            return Class.forName("com.cleanroommc.bogosorter.ShortcutHandler").getField("SetCanTakeStack");
        } catch (ClassNotFoundException absent) {
            return null;
        } catch (ReflectiveOperationException | LinkageError error) {
            Reference.logger.warn("Could not find the inventory shortcut guard", error);
            return null;
        }
    }

    private static InvTweaksGuard findInvTweaksGuard() {
        try {
            Class<?> type = Class.forName("invtweaks.InvTweaks");
            Method getInstance = type.getMethod("getInstance");
            Field sortKeyEnabled = type.getDeclaredField("sortKeyEnabled");
            Field storedFocusedSlot = type.getDeclaredField("storedFocusedSlot");
            sortKeyEnabled.setAccessible(true);
            storedFocusedSlot.setAccessible(true);
            return new InvTweaksGuard(getInstance, sortKeyEnabled, storedFocusedSlot);
        } catch (ClassNotFoundException absent) {
            return null;
        } catch (ReflectiveOperationException | LinkageError error) {
            Reference.logger.warn("Could not find the Inventory Tweaks guard", error);
            return null;
        }
    }

    public static <T> T click(Supplier<T> action) {
        return withGuard(BOGO_GUARD, () -> withInvTweaksGuard(INV_TWEAKS_GUARD, action));
    }

    static <T> T withGuard(Field guard, Supplier<T> action) {
        if (guard == null) return action.get();
        final boolean previous;
        try {
            previous = guard.getBoolean(null);
            guard.setBoolean(null, true);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("Could not enable inventory clicks", error);
        }
        try {
            return action.get();
        } finally {
            try {
                guard.setBoolean(null, previous);
            } catch (IllegalAccessException error) {
                throw new IllegalStateException("Could not restore the inventory shortcut guard", error);
            }
        }
    }

    static <T> T withInvTweaksGuard(InvTweaksGuard guard, Supplier<T> action) {
        if (guard == null) return action.get();
        final Object instance;
        try {
            instance = guard.getInstance.invoke(null);
        } catch (ReflectiveOperationException error) {
            Reference.logger.warn("Could not obtain the Inventory Tweaks instance", error);
            return action.get();
        }
        if (instance == null) return action.get();
        final boolean previousSortKey;
        try {
            previousSortKey = guard.sortKeyEnabled.getBoolean(instance);
            guard.sortKeyEnabled.setBoolean(instance, false);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("Could not pause Inventory Tweaks sorting", error);
        }
        try {
            return action.get();
        } finally {
            try {
                guard.storedFocusedSlot.setInt(instance, -1);
                guard.sortKeyEnabled.setBoolean(instance, previousSortKey);
            } catch (IllegalAccessException error) {
                throw new IllegalStateException("Could not restore Inventory Tweaks state", error);
            }
        }
    }
}
