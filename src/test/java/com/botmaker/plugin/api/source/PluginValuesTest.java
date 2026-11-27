// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.source;

import com.botmaker.plugin.api.StudioServices;
import com.botmaker.plugin.api.managed.ManagedId;
import com.botmaker.plugin.api.managed.ManagedMarker;
import com.botmaker.plugin.api.slot.TypeRef;
import com.botmaker.plugin.api.slot.ValueContext;
import com.botmaker.plugin.api.source.PluginValues.Member;
import com.botmaker.plugin.api.value.Ref;
import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The typed {@link PluginValues} and {@link ValueContext#member(ManagedValue)} operations: a {@link Member} owns the
 * {@code "Group.NAME"} spelling, and each typed operation reaches a host through the id its declaration carries.
 */
class PluginValuesTest {

    @ManagedMarker
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.TYPE, ElementType.METHOD})
    public @interface Mark {

        Id value();

        enum Id implements ManagedId<Holder> { NAMES }

        enum Holder { NAMES }
    }

    private static final ManagedValue<String> NAMES =
            ManagedValue.openSet(Mark.Id.NAMES).of(String.class).in(Mark.Holder.NAMES).because("Mine.");

    @Test
    void aMemberIsSpelledAsItsEnumAndNameAndParsedBack() {
        assertEquals("ORE", Member.of("ORE").toString());
        assertEquals("Collect.WON", Member.of("Collect", "WON").toString());
        assertEquals(Member.of("Collect", "WON"), Member.parse("Collect.WON"));
        assertEquals(Member.of("ORE"), Member.parse("ORE"));
        assertTrue(Member.parse("Collect.WON").grouped());
        assertFalse(Member.of("ORE").grouped());
        assertEquals(Member.of("Collect", "LOST"), Member.of("Collect", "WON").renamed("LOST"));
        assertNotEquals(Member.of("WON"), Member.of("Collect", "WON"));
    }

    @Test
    void aMemberWithNoNameOrABlankEnumIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Member.of(" "));
        assertThrows(IllegalArgumentException.class, () -> Member.of(" ", "WON"));
        assertThrows(IllegalArgumentException.class, () -> Member.parse(null));
        assertThrows(IllegalArgumentException.class, () -> Member.parse("a.b.c"));
        assertThrows(IllegalArgumentException.class, () -> Member.parse("Collect."));
    }

    @Test
    void aHostWithNoSourceTreeRefusesEveryWrite() {
        assertEquals(Optional.of(PluginValues.NO_SOURCE_TREE), PluginValues.NONE.create(NAMES));
        assertEquals(Optional.of(PluginValues.NO_SOURCE_TREE), PluginValues.NONE.add(NAMES, Member.of("ORE"), "o"));
        assertEquals(Optional.of(PluginValues.NO_SOURCE_TREE), PluginValues.NONE.remove(NAMES, Member.of("ORE")));
        assertFalse(PluginValues.NONE.createMethod(PluginValues.MethodShape.VOID, "Bot", "goHome").written());
        assertTrue(PluginValues.NONE.members(NAMES).isEmpty());
        assertTrue(PluginValues.NONE.methods(PluginValues.MethodShape.VOID).isEmpty());
        assertTrue(PluginValues.NONE.open(NAMES).isEmpty());
        Ref.Of1<String, Integer> parse = Integer::parseInt;
        assertEquals(Optional.of(PluginValues.NO_SOURCE_TREE),
                PluginValues.NONE.appendCall("Bot::body", parse, PluginValues.Argument.value("1")));
    }

    @Test
    void aRecordsComponentIsAJdkClassOrARecordOfItsSetAloneOrListed() {
        PluginValues.Component name = PluginValues.Component.of("name", String.class);
        assertEquals("java.lang.String", name.type());
        assertFalse(name.isRecord());
        assertFalse(name.isList());
        PluginValues.Component badges = PluginValues.Component.ofRecord("badges", "Badge").listed();
        assertEquals("Badge", badges.type());
        assertTrue(badges.isRecord());
        assertTrue(badges.isList());
        assertEquals("List<Badge> badges", badges.toString());
        assertEquals(PluginValues.Component.ofRecord("badges", "Badge").listed(), badges);
        assertNotEquals(PluginValues.Component.ofRecord("badges", "Badge"), badges);
        assertThrows(IllegalArgumentException.class, () -> PluginValues.Component.of("n", int.class));
        assertThrows(IllegalArgumentException.class, () -> PluginValues.Component.of("n", PluginValuesTest.class),
                "a plugin's class is no class a bot names without it");
        assertThrows(IllegalArgumentException.class, () -> PluginValues.Component.ofRecord(" ", "Badge"));
        assertEquals("RecentApp", PluginValues.RecordOf.of("RecentApp", List.of(name)).name());
        assertEquals(List.of(), PluginValues.NONE.records(NAMES));
        assertEquals(Optional.of(PluginValues.NO_SOURCE_TREE),
                PluginValues.NONE.addRecord(NAMES, "RecentApp", List.of(name)));
    }

    @Test
    void anArgumentIsAValueOrAMemberOfASet() {
        PluginValues.Argument written = PluginValues.Argument.value(3);
        assertEquals(3, written.value());
        assertEquals(null, written.member());
        PluginValues.Argument named = PluginValues.Argument.member(NAMES, Member.of("ORE"));
        assertEquals(Member.of("ORE"), named.member());
        assertEquals(NAMES, named.set());
        assertEquals(null, named.value());
        assertThrows(NullPointerException.class, () -> PluginValues.Argument.value(null));
        assertThrows(NullPointerException.class, () -> PluginValues.Argument.member(NAMES, null));
    }

    @Test
    void aContextThatNamesNoMemberRefusesToWriteOne() {
        ValueContext ctx = new ValueContext() {
            @Override public TypeRef type() { return TypeRef.unresolved("String"); }
            @Override public <T> Optional<T> value(Class<T> type) { return Optional.empty(); }
            @Override public void set(Object value) { }
            @Override public String source() { return "Names.ORE"; }
            @Override public StudioServices services() { return null; }
        };

        assertTrue(ctx.member(NAMES).isEmpty());
        assertTrue(ctx.writeMember(NAMES, Member.of("ORE")).isPresent());
        assertTrue(ctx.writeMember(NAMES, null).isPresent(), "no member is refused, not thrown");
    }
}
