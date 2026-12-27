// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.source;

import com.botmaker.plugin.api.slot.ValueContext;
import com.botmaker.plugin.api.value.Expr;

import com.botmaker.bot.calls.CalledBot;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A plugin's own values, as they are written in the bot's Java.
 *
 * <p>Each one is a method marked with the plugin's own annotation ({@code @SdkValue(SdkValue.Id.SETTINGS)},
 * meta-annotated {@link com.botmaker.plugin.api.managed.ManagedMarker}) in the bot's own source — in the file the
 * host wrote when the plugin was added, or that {@link #create} wrote. Its id is
 * {@link com.botmaker.plugin.api.source.ManagedValue#idOf} that constant: the enum's binary name and the
 * constant's ({@code com.example.SdkValue$Id.SETTINGS}). The host finds the method by that id, works out its type
 * from the method's declared return type, and hands back a {@link ValueContext} over the expression the method
 * returns — the same context a slot on the canvas and a row in the Parameters window are edited through. So a plugin's own window reads
 * and writes its value with the interface it already knows, and no second way to edit a value exists.
 *
 * <p><b>Addressed by the declaration, never by its id's spelling.</b> Every operation takes the plugin's own
 * {@link ManagedValue} constant, and a constant of an open set is a {@link Member}: a plugin never spells an id
 * or a {@code "Group.NAME"}. (The 0.8 operations taking a {@code String} id went in 0.9.0.)
 *
 * <h2>This is where a plugin's JSON went</h2>
 *
 * <p>Until this interface, a plugin kept its data in {@code plugins/<id>/<name>.json} and a bot read it back
 * by name at runtime. That is the arrangement {@code docs/refactor/33-plugin-java.md} exists to remove: a
 * name renamed in Java is a compile error, while the same rename against JSON is a silently empty value
 * three screens into a run. A value that lives in the bot's own source is one a developer with no BotMaker
 * installed can read, grep, refactor and hand to a compiler.
 *
 * <h2>What ids are there, open one — and for an open set, its constants</h2>
 *
 * <p>For a value held by one method: what ids are there, and open one. For an open set — a whole class of
 * constants, {@code Pictures} — the same two questions one level down ({@link #members(ManagedValue)},
 * {@link #open(ManagedValue, Member)}), plus the five changes a set undergoes: {@link #add(ManagedValue, Member,
 * Object) add}, {@link #rename(ManagedValue, Member, String) rename}, {@link #repoint(ManagedValue, Member, Member,
 * String) repoint}, {@link #remove(ManagedValue, Member) remove}, {@link #moveBefore(ManagedValue, Member, Member)
 * moveBefore}. Everything else — where the file is, which buffer is unsaved, how to make
 * the write undoable, what refers to a constant, whether the bot still compiles — is the host's, and a plugin asking
 * about any of it would be asking about the editor rather than about its own data.
 *
 * <p><b>By binding, never by spelling.</b> A find-and-replace over how a plugin guesses its names are spelled
 * misses a qualified use, a static import or a class the user renamed, and renames the uses but not the
 * declaration. A constant's uses are what javac resolves to it, and a rename or repoint that would stop the bot compiling
 * is refused. A path literal a user wrote in their own code is theirs and nothing matches it.
 *
 * <p><b>Reading may fail, and that is ordinary.</b> A user may hand-edit a marked method's body into
 * something that is not a single {@code return <expression>;}, or use a value type no loaded plugin
 * registers. The host shows that read-only with a sentence saying why, and {@link #open} answers empty: the
 * value is intact and the user has not lost anything, so this is a state to report rather than repair.
 *
 * <p>Every operation but {@link #ids} and {@link #open(ManagedValue)} is a {@code default} answering what a host
 * with no source tree answers: empty, or {@link #NO_SOURCE_TREE}.
 */
public interface PluginValues {

    /**
     * Every managed id this plugin has in the open project, in no promised order.
     *
     * <p>Empty when the plugin's file is not in the project — it was never added, or the user deleted it.
     * That is not an error: a plugin whose file is gone has no values, and offering to put it back is a
     * better answer than writing one uninvited.
     */
    List<String> ids();

    /**
     * The value {@code value} declares, or empty when there is none to edit.
     *
     * <p>Empty means <em>no method with that id</em>, <em>its body is not a single return</em>, or <em>its
     * type is one nothing registers</em> — three different sentences to a user, one answer to a plugin,
     * because a plugin's response to all three is the same: do not offer to edit it.
     *
     * <p>The context writes through the host's ordinary path, so a write lands in the open buffer as well as
     * the file and takes one history entry. Calling {@link ValueContext#set} repeatedly is fine; each call
     * replaces what the last one wrote.
     */
    Optional<ValueContext> open(ManagedValue<?> value);

    /**
     * Writes the class that holds {@code value} when the project has none, and answers why not when it did not.
     *
     * <p>The host creates {@code <holder>.java} in the bot's {@code plugins/<groupId>/<artifactId>/} package once, the
     * plugin's coordinate with each part spelled as one package name ({@code com_example/my_plugin}) —
     * every method-shaped value of the declaring plugin with the same {@link ManagedValue#holder}, each
     * returning the value it is declared to start as, else its type's fresh value — and never overwrites a file that
     * exists. From then on it is the user's. It does not edit {@code main}: the status line says what to add.
     *
     * <p>Only the host can: it alone knows the bot's package and the grammar a fresh value is written in.
     * Empty when {@code value} is now there to {@link #open}, including when it already was.
     *
     * @return empty on success, else the sentence to show — no plugin declares {@code value} with a holder, no
     *         project is open, or the file could not be written
     */
    default Optional<String> create(ManagedValue<?> value) {
        return Optional.of(NO_SOURCE_TREE);
    }

    // ── an open set ─────────────────────────────────────────────────────────────────────────────────────
    //
    // A ManagedValue.openSet is a whole class — @SdkValue(SdkValue.Id.PICTURES) on Pictures — whose public
    // static final constants, or an enum's constants for a set declared ofEnum, the plugin adds, renames and
    // removes. Every operation below is addressed by the set's declaration and one constant's Member, and every
    // one is done by binding: the host resolves the constant and changes what javac says refers to it, never a
    // spelling. Each is total and refuses with the sentence to show.

    /**
     * One constant of an open set: its name, and for a set of nested enums ({@link ManagedOpenSet.EnumGroups}) the
     * simple name of the enum it is in — {@code Collect.WON} is {@code Member.of("Collect", "WON")}. In a set of
     * nested classes ({@link ManagedClasses}) a field is named by the constant holding its class's
     * instance — {@code Screens.MARKET.beerBuy} is {@code Member.of("MARKET", "beerBuy")} — and
     * {@code Member.of("MARKET")} is the class itself.
     *
     * <p>A value, compared by its parts. It owns the one spelling a member crosses as, {@code "Group.NAME"} or
     * {@code "NAME"} ({@link #toString}), so no plugin joins or splits one by hand.
     */
    final class Member {

        private final String group;
        private final String name;

        private Member(String group, String name) {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("a member needs a name");
            if (group != null && group.isBlank()) throw new IllegalArgumentException(name + ": a blank group");
            this.group = group == null ? null : group.trim();
            this.name = name.trim();
        }

        /** A constant of a set of one class: {@code Pictures.ORE} is {@code Member.of("ORE")}. */
        public static Member of(String name) {
            return new Member(null, name);
        }

        /** A constant of the nested enum {@code group}: {@code Activities.Collect.WON}. */
        public static Member of(String group, String name) {
            return new Member(Objects.requireNonNull(group, "group"), name);
        }

        /**
         * The member {@code spelled} names, {@code "Collect.WON"} or {@code "ORE"} — the spelling a host reads off
         * the source. Throws for {@code null}, blank, or more than one dot.
         */
        static Member parse(String spelled) {
            if (spelled == null) throw new IllegalArgumentException("no member spelled");
            int dot = spelled.indexOf('.');
            if (dot < 0) return of(spelled);
            if (spelled.indexOf('.', dot + 1) >= 0) throw new IllegalArgumentException(spelled + " is not a member");
            return of(spelled.substring(0, dot), spelled.substring(dot + 1));
        }

        /**
         * The member {@code spelled} names, {@code "Collect.WON"} or {@code "ORE"} — the spelling a host reads off
         * the source. Empty for {@code null}, blank, or more than one dot.
         */
        public static Optional<Member> read(String spelled) {
            try {
                return Optional.of(parse(spelled));
            } catch (IllegalArgumentException notAMember) {
                return Optional.empty();
            }
        }

        /** The nested enum's simple name, or {@code null} in a set of one class. */
        public String group() {
            return group;
        }

        /** The constant's own name: {@code WON}. */
        public String name() {
            return name;
        }

        /** Whether this is a constant of a nested enum. */
        public boolean grouped() {
            return group != null;
        }

        /** This member under {@code newName}, in the same enum. */
        public Member renamed(String newName) {
            return new Member(group, newName);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Member that && Objects.equals(group, that.group) && name.equals(that.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(group, name);
        }

        /** {@code "Collect.WON"}, or {@code "ORE"} in a set of one class. */
        @Override
        public String toString() {
            return group == null ? name : group + "." + name;
        }
    }

    /**
     * One place the bot's source refers to a constant, for the list a refusal shows. Built by the host.
     *
     * @param file the source file
     * @param line 1-based
     * @param text the line, trimmed
     */
    record Use(Path file, int line, String text) {}

    /**
     * The constants the open set {@code set} holds, in the order they are written. Empty when the project has no
     * class carrying its mark.
     */
    default List<Member> members(ManagedValue<?> set) {
        return List.of();
    }

    /**
     * The constant of {@code set} that {@code named} names: an argument read off the bot, {@code from(HOME.market)}'s
     * {@code HOME.market} being {@code Member.of("HOME", "market")} of the screens, or one
     * {@link com.botmaker.plugin.api.StudioServices#constant} gave. What an editor reads a reference by without
     * evaluating it, found by the host's own reading of the bot, never by a label. Empty for an expression naming
     * none of {@code set}'s constants, or on a host with no project.
     */
    default Optional<Member> member(ManagedValue<?> set, Expr<?> named) {
        return Optional.empty();
    }

    /**
     * One constant's initialiser as a value — {@code new ImageTemplate("…/ore.png")} for {@code Pictures.ORE}
     * — read and written through the same context a slot is. Empty when there is no such constant, or its
     * initialiser is not one the grammar reads, and always for an enum set's constant
     * ({@link ManagedOpenSet.OneEnum}), whose name is all it has.
     */
    default Optional<ValueContext> open(ManagedValue<?> set, Member member) {
        return Optional.empty();
    }

    /**
     * Declares {@code public static final <T> member = <value>;} in the open set's class, {@code T} being the
     * value's class and the initialiser written by the grammar. Refused when the name is not a Java name, is
     * already taken, or the value is one no loaded plugin declares. In an enum set ({@link ManagedOpenSet.OneEnum})
     * it is the bare constant {@code member}, and {@code value} — what {@link ManagedOpenSet.OneEnum#byName} makes
     * of it — is only checked.
     */
    default <E> Optional<String> add(ManagedValue<E> set, Member member, E value) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /**
     * {@link #add(ManagedValue, Member, Object)} of a value its calls build ({@code Button.of(Pictures.OK).tried()}),
     * given as the expression to write: the constants and parameters it names are written as names, and a value whose
     * calls build it can be declared no other way. Refused as the other form is.
     */
    default <E> Optional<String> add(ManagedValue<E> set, Member member, Expr<? extends E> value) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /** Every use of the constant outside its own declaration. Empty when it is unused or cannot be resolved. */
    default List<Use> uses(ManagedValue<?> set, Member member) {
        return List.of();
    }

    /**
     * Renames the constant to {@code newName} — its own name, the enum it is in unchanged — and every use of it:
     * the host's one rename, by binding, refused when the bot would stop compiling. Exact, so nothing is marked
     * for review.
     */
    default Optional<String> rename(ManagedValue<?> set, Member member, String newName) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /**
     * Points every use of {@code member} at {@code replacement}, another constant of the same set. That is a
     * guess on the user's behalf, so each function it touched is marked {@code @Refactor(note)} where the bot
     * can compile the mark; a blank note marks nothing. Refused when either constant is missing or the result
     * would add a compile error. The declaration of {@code member} stays: {@link #remove(ManagedValue, Member)}
     * it after.
     */
    default Optional<String> repoint(ManagedValue<?> set, Member member, Member replacement, String note) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /** Deletes the constant's declaration. Refused while anything uses it, the uses listed in the sentence. */
    default Optional<String> remove(ManagedValue<?> set, Member member) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /**
     * Declares {@code member} just above {@code before}, another constant of the same set, when it is written
     * below it; nothing is written when it already comes first. What a plugin asks when one constant's initialiser
     * is to read another: javac refuses a static field read above its declaration, so the one read moves up.
     *
     * <p>The declaration moves whole, its javadoc and annotations with it; nothing that uses it changes. Refused
     * when either constant is missing, they are one constant, {@code member} shares its declaration with another
     * field, or the bot would not compile after the move — {@code member}'s own initialiser reads a constant
     * declared between the two. Always refused in an enum set ({@link ManagedOpenSet.OneEnum}, a set of
     * nested enums): an enum constant reads no other, and moving one changes its {@code ordinal()} and
     * {@code values()}.
     */
    default Optional<String> moveBefore(ManagedValue<?> set, Member member, Member before) {
        return Optional.of(NO_SOURCE_TREE);
    }

    // ── a set of nested enums ───────────────────────────────────────────────────────────────────────────
    //
    // A ManagedValue.openSet(…).ofEnumGroups(…) holder is a class of enums nested in it, one per group:
    // Activities { enum Collect implements Outcome { NEXT, WON } }. Every operation above takes a member of such
    // a set as Member.of("Collect", "WON"), and members(set) lists them so. The operations below are on whole
    // enums, named by their simple name, and are done by binding as the ones above are.

    /** The simple names of the enums nested in the grouped set {@code set}, in the order they are written. */
    default List<String> groups(ManagedValue<?> set) {
        return List.of();
    }

    /**
     * Declares {@code public enum group implements <element> { constants… }} in the grouped set's class, after
     * its last one. Refused when the name is not a Java name or is taken, or {@code constants} is empty: an
     * enum a method returns needs a constant to return.
     */
    default Optional<String> addGroup(ManagedValue<?> set, String group, List<String> constants) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /** Renames the nested enum and every use of it — its class literal, its constants' qualifiers — by binding. */
    default Optional<String> renameGroup(ManagedValue<?> set, String group, String newName) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /** Deletes the nested enum. Refused while anything uses it or one of its constants, the uses listed. */
    default Optional<String> removeGroup(ManagedValue<?> set, String group) {
        return Optional.of(NO_SOURCE_TREE);
    }

    // ── a set of nested classes ─────────────────────────────────────────────────────────────────────────
    //
    // A ManagedValue.openSet(…).ofClasses(…) holder is a class of classes nested in it, each with the constant that
    // holds its one instance: Screens { static final class Market extends Screen { Button beerBuy = …; setup() }
    // static final Market MARKET = new Market(); }. The constant is the group: groups(set) lists MARKET, and
    // renameGroup and removeGroup rename or delete the class and its constant together (the class keeps the
    // constant's name in UpperCamelCase when it had it). A field is Member.of("MARKET", "beerBuy"): members(set)
    // lists every class's fields, and open, add, uses, rename, repoint and remove act on one — add declaring
    // public final <its class> beerBuy = <value>; in the class. Member.of("MARKET") is the class itself: open
    // reads and writes what its setup method returns. moveBefore is refused for both.

    /**
     * Declares {@code public static final class <Member> extends <element> { @Override public <S> setup() { return
     * <setup>; } }} and {@code public static final <Member> member = new <Member>();} after the set's last class,
     * the class named after {@code member} in UpperCamelCase ({@code FAVORED_SHOP} is {@code FavoredShop}) and the
     * setup the expression to write, {@code Expr.call(Setup::named, Expr.of("Market"))}. Refused when the set is not
     * of classes, a name is not a Java name or is taken, or {@code setup} is not a value of the setup method's type.
     */
    default Optional<String> addClass(ManagedValue<?> set, String member, Expr<?> setup) {
        return Optional.of(NO_SOURCE_TREE);
    }

    // ── a set of records ────────────────────────────────────────────────────────────────────────────────
    //
    // A ManagedValue.openSet(…).ofRecords() holder is a class of records nested in it, data only:
    // Shapes { public record RecentApp(String name, List<Badge> badges) {} public record Badge(String label) {} }.
    // A record is a member by its simple name (2026-11-27): records(set) lists each with its components, and
    // addRecord declares one. Nothing reads or writes a record's body: it has none.

    /**
     * One component of a record of a set of records ({@link ManagedOpenSet.OfRecords}): its name and what it holds,
     * a JDK class or another record of the same set, alone or as a {@code List} of it. A value, compared by its
     * parts; a type crosses as its binary name ({@code java.lang.String}) or the record's simple name, never as a
     * class the host loads.
     */
    final class Component {

        private final String name;
        private final String type;
        private final boolean ofSet;
        private final boolean list;

        private Component(String name, String type, boolean ofSet, boolean list) {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("a component needs a name");
            if (type == null || type.isBlank()) throw new IllegalArgumentException(name + ": no type");
            this.name = name.strip();
            this.type = type.strip();
            this.ofSet = ofSet;
            this.list = list;
        }

        /**
         * A component holding a JDK class: {@code Component.of("name", String.class)} is {@code String name}.
         *
         * @throws IllegalArgumentException when {@code type} is missing, primitive, an array, generic (a list is
         *                                  {@link #listed()}) or no {@code java.} class (a bot names it with no plugin)
         */
        public static Component of(String name, Class<?> type) {
            if (type == null || type.isPrimitive() || type.isArray() || type.getTypeParameters().length > 0
                    || !type.getName().startsWith("java.")) {
                throw new IllegalArgumentException(name + ": a component holds a JDK class or a record of its set, "
                        + "not " + (type == null ? "nothing" : type.getName()));
            }
            return new Component(name, type.getName(), false, false);
        }

        /** A component holding another record of the same set, by its simple name: {@code Badge badge}. */
        public static Component ofRecord(String name, String record) {
            return new Component(name, record, true, false);
        }

        /** This component as a {@code List} of what it holds: {@code List<Badge> badges}. */
        public Component listed() {
            return new Component(name, type, ofSet, true);
        }

        /** The component's name, {@code badges}. */
        public String name() {
            return name;
        }

        /** The binary name of its JDK class, {@code java.lang.String}, or the simple name of its record. */
        public String type() {
            return type;
        }

        /** Whether it holds a record of the same set ({@link #type()} is that record's simple name). */
        public boolean isRecord() {
            return ofSet;
        }

        /** Whether it holds a {@code List} of its type. */
        public boolean isList() {
            return list;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Component that && name.equals(that.name) && type.equals(that.type)
                    && ofSet == that.ofSet && list == that.list;
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, type, ofSet, list);
        }

        /** {@code List<Badge> badges}, {@code java.lang.String name}: for a message, never parsed. */
        @Override
        public String toString() {
            return (list ? "List<" + type + ">" : type) + " " + name;
        }
    }

    /**
     * A record of a set of records as the bot declares it: its simple name and its components in order. Built by the
     * host ({@link #records}), which says only a record whose every component it can say.
     */
    final class RecordOf {

        private final String name;
        private final List<Component> components;

        private RecordOf(String name, List<Component> components) {
            this.name = Objects.requireNonNull(name, "name");
            this.components = List.copyOf(components);
        }

        /** The record {@code name} with {@code components}, as a host read it. */
        public static RecordOf of(String name, List<Component> components) {
            return new RecordOf(name, components);
        }

        /** Its simple name, {@code RecentApp}. */
        public String name() {
            return name;
        }

        /** Its components, in the order they are declared. */
        public List<Component> components() {
            return components;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof RecordOf that && name.equals(that.name) && components.equals(that.components);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, components);
        }

        @Override
        public String toString() {
            return name + components;
        }
    }

    /**
     * The records the set of records {@code set} holds, in the order they are written, each with its components.
     * Empty when the set is not of records or the project has no class marked with it. A record with a component
     * no {@link Component} can say (a primitive, a class of the bot, a raw {@code List}) is left out whole, so a
     * record listed here is the whole record; its name is still taken for {@link #addRecord}.
     */
    default List<RecordOf> records(ManagedValue<?> set) {
        return List.of();
    }

    /**
     * Declares {@code public record <name>(<components>) {}} after the set's last record, a {@code List} component
     * as {@code java.util.List} of its type. Refused when the set is not of records, {@code name} is not a Java
     * name or is taken, there is no component, two have one name, or one names a record the set lacks.
     *
     * @return empty on success, else the sentence to show
     */
    default Optional<String> addRecord(ManagedValue<?> set, String name, List<Component> components) {
        return Optional.of(NO_SOURCE_TREE);
    }

    // ── the bot's methods ───────────────────────────────────────────────────────────────────────────────

    /**
     * Every {@code public static} method with no parameter in the bot's own sources returning the nested enum
     * {@code group} of the grouped set {@code set}, each as the method reference a bot writes,
     * {@code Collect::body}, in source order.
     *
     * <p>What a plugin offers where a value names "the method that does this". The reference is the text the value
     * crosses as ({@code docs/architecture/two-strings.md}), compared and never parsed.
     */
    default List<String> methods(ManagedValue<?> set, String group) {
        return List.of();
    }

    /**
     * Every {@code public static} method with no parameter of the shape {@code shape} in the bot's own sources, as
     * {@link #methods(ManagedValue, String)} lists them.
     */
    default List<String> methods(MethodShape shape) {
        return List.of();
    }

    /** What a method of the bot's that a plugin's value names returns, besides a nested enum of a grouped set. */
    enum MethodShape {
        /** {@code public static void method() {}}: a method that does something. */
        VOID,
        /**
         * {@code public static boolean method() { return false; }}, the author writing when it holds: what can say
         * when something holds — a way into a screen open only while an event runs.
         */
        BOOLEAN
    }

    /**
     * The simple names of the bot's own top-level classes a method can be written into, in source order —
     * {@code Gamebot}, {@code Collect} — the plugins' value holders left out.
     *
     * <p>What a plugin offers beside {@link #createMethod(ManagedValue, String, String, String)}: the bot's
     * author picks the class the new method goes in, or types a new name, which that call then creates.
     */
    default List<String> classes() {
        return List.of();
    }

    /**
     * Writes {@code public static <group> method() { return <group>.<its first constant>; }} into the bot's class
     * {@code className}, creating the class beside the bot's main one when there is none.
     *
     * <p>Refused when either name is not a Java name, the method is already there, or the bot would not compile.
     *
     * @return the method reference written, {@code Collect::body}, or the sentence saying why nothing was
     */
    default MethodWrite createMethod(ManagedValue<?> set, String group, String className, String method) {
        return new MethodWrite(null, NO_SOURCE_TREE);
    }

    /** {@link #createMethod(ManagedValue, String, String, String)} for a method of the shape {@code shape}. */
    default MethodWrite createMethod(MethodShape shape, String className, String method) {
        return new MethodWrite(null, NO_SOURCE_TREE);
    }

    /**
     * What {@link #createMethod(ManagedValue, String, String, String)} did: the reference written, or why nothing
     * was.
     *
     * @param reference {@code Collect::body}, or null when refused
     * @param refusal   the sentence to show, or null when written
     */
    record MethodWrite(String reference, String refusal) {

        /** Whether the method was written. */
        public boolean written() {
            return reference != null;
        }
    }

    // ── a call written into the bot's method ────────────────────────────────────────────────────────────

    /**
     * Appends {@code call;} to the bot's method {@code method} — {@code Tavern::body}, as
     * {@link #methods(ManagedValue, String)} lists it — as its last statement, before a closing {@code return}.
     *
     * <p>What a plugin writes when its window records what the bot's author did: a press on the SDK's screen map
     * becomes {@code Navigate.press(Screens.TAVERN.beerBuy);} in the activity's body, from
     * {@code Expr.call(Navigate::press, beerBuy)} with {@code beerBuy} one of the expressions
     * {@link com.botmaker.plugin.api.StudioServices#constants} listed, so the bot names the constant. The host writes
     * each class the call names and imports it. No Java text crosses. The write is one step of Project History,
     * undone as one.
     *
     * <p>Refused, with the sentence to show, when the bot has no such method, {@code call} is no call of a loaded
     * plugin's, or the bot would not compile.
     *
     * @return empty when written, else why nothing was
     */
    default Optional<String> appendCall(String method, Expr<?> call) {
        return Optional.of(NO_SOURCE_TREE);
    }

    // ── a during-a-run parameter ────────────────────────────────────────────────────────────────────────
    //
    // What a run keeps between runs is a method of a group in the bot's params/ folder, value included. Only the host
    // can add one, as only it writes params/; only it can read one back and set it to its starting value, what the
    // method returns. A parameter changed outside a run never crosses here.

    /**
     * The bot's during-a-run parameters with their values and their age; none on a host with no project.
     */
    default List<RunParameter> runParameters() {
        return List.of();
    }

    /**
     * Who a run of the bot started now would play as (2026-12-27): the value of its identity parameter on this PC, else
     * its author's default. A run a pool deals an identity to is another. Empty for a bot with no such parameter, one
     * set to no identity, a bot not compiled yet, and on a host with no project. It reads the bot's files: call it off
     * the window's thread.
     */
    default Optional<BotIdentity> identity() {
        return Optional.empty();
    }

    /**
     * The during-a-run parameter {@code named} names, an expression a host gave ({@code StudioServices.reference},
     * {@code StudioServices.parameters}): its type, value and age, found by the host's own reading, never by a label.
     * Empty for an expression naming none, or a parameter that does not change during a run.
     */
    default Optional<RunParameter> runParameter(Expr<?> named) {
        return Optional.empty();
    }

    /**
     * Adds the during-a-run parameter {@code write} to its group, in {@code params/}, creating the
     * group when the bot has none of that name.
     *
     * @return empty on success, else the sentence to show: the name is taken, the group is a plugin's, or nothing
     *         could be written
     */
    default Optional<String> addRunParameter(ParameterWrite write) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /**
     * Sets the during-a-run parameter {@code name} of {@code group} back to its starting value, its time gone.
     *
     * @return empty on success, else the sentence to show: there is no such parameter, or its value could not be
     *         set back
     */
    default Optional<String> forgetRunParameter(String group, String name) {
        return Optional.of(NO_SOURCE_TREE);
    }

    /**
     * The bots this bot links to call, each by the name of its constant in the host's {@code calls/Bots.java}
     * ({@code GOOGLE_CHOOSE_ACCOUNT}), in the pom's order: a plugin's value holding one of them is written as that
     * constant. None on a host with no project.
     */
    default Map<String, CalledBot> calledBots() {
        return Map.of();
    }

    /** What every write answers on a host with no project behind it. */
    String NO_SOURCE_TREE = "This host keeps no source tree.";

    /**
     * A host that keeps no source tree: no ids, nothing to open.
     *
     * <p>Total rather than absent, as {@code Runs.NONE} is, so the
     * {@code botmaker} CLI's validator can construct a plugin and let it ask without a null check reaching
     * plugin code.
     */
    PluginValues NONE = new PluginValues() {

        @Override
        public List<String> ids() {
            return List.of();
        }

        @Override
        public Optional<ValueContext> open(ManagedValue<?> value) {
            return Optional.empty();
        }
    };
}
