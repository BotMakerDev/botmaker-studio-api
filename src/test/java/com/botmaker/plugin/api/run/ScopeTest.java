// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScopeTest {

    enum Axis implements ScopeAxis {
        WORLD, SERVER, ACCOUNT {
            @Override
            public boolean identity() {
                return true;
            }
        }
    }

    /** Not an enum: refused as an axis. */
    static final ScopeAxis LOOSE = () -> "LOOSE";

    @Test
    void projectKeepsOrder() {
        Scope run = Scope.of(Axis.WORLD, "w1").and(Axis.SERVER, "eu-3").and(Axis.ACCOUNT, "a7");
        Scope session = run.project(Set.of(Axis.ACCOUNT, Axis.WORLD));
        assertEquals(List.of(ScopePart.of(Axis.WORLD, "w1"), ScopePart.of(Axis.ACCOUNT, "a7")), session.parts());
        assertEquals(Scope.of(Axis.WORLD, "w1").and(Axis.ACCOUNT, "a7"), session);
        assertTrue(run.contains(Set.of(Axis.WORLD, Axis.ACCOUNT)));
        assertFalse(session.contains(Set.of(Axis.SERVER)));
        assertTrue(run.project(Set.of()).isEmpty());
    }

    @Test
    void aScopeHasOnePartAnAxisAndAnEnumAxis() {
        assertThrows(IllegalArgumentException.class, () -> Scope.of(Axis.WORLD, "w1").and(Axis.WORLD, "w2"));
        assertThrows(IllegalArgumentException.class, () -> ScopePart.of(LOOSE, "x"));
        assertThrows(IllegalArgumentException.class, () -> ScopePart.of(Axis.WORLD, " "));
        assertEquals(ScopeTest.Axis.class, ScopePart.of(Axis.ACCOUNT, "a7").axisType().orElseThrow(),
                "a constant with a body still names its enum");
        assertTrue(Axis.ACCOUNT.identity());
        assertFalse(Axis.WORLD.identity());
    }

    @Test
    void aKeyPartIsTheRunsValueOfAType() {
        Scope session = Scope.of(Axis.WORLD, "w1").andKey("com.game.Shapes$Server");
        assertEquals(Set.of("com.game.Shapes$Server"), session.keys());
        assertEquals(Set.of(Axis.WORLD), session.axes());
        ScopePart server = session.parts().get(1);
        assertTrue(server.axis().isEmpty());
        assertEquals("", server.value());
        assertEquals("Shapes.Server", server.toString());
        assertThrows(IllegalArgumentException.class, () -> session.andKey("com.game.Shapes$Server"));
        assertThrows(IllegalArgumentException.class, () -> ScopePart.key("a b"));
        assertEquals(Scope.of(Axis.WORLD, "w1"), session.project(Set.of(Axis.WORLD)), "a key part is never projected");
    }

    @Test
    void aLockIsAScopeAndACapacity() {
        Scope alice = Scope.of(Axis.WORLD, "w1").and(Axis.ACCOUNT, "alice");
        assertEquals(Lock.alone(alice), Lock.of(alice, 1));
        assertNotEquals(Lock.alone(alice), Lock.of(alice, 2));
        assertThrows(IllegalArgumentException.class, () -> Lock.of(alice, 0));
        assertThrows(IllegalArgumentException.class, () -> Lock.alone(Scope.NONE));
        assertEquals(List.of(Lock.alone(alice)),
                RunStart.of(alice, List.of(Lock.alone(alice), Lock.alone(alice))).locks(), "each once");
    }
}
