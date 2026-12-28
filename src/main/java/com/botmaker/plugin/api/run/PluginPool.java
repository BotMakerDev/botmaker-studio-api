// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import com.botmaker.plugin.api.StudioServices;
import com.botmaker.plugin.api.source.ManagedParam;

import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What several runs at once are dealt (2026-11-15): the values this PC has, so no two live runs get the same one, but
 * where {@link #sharing} lets several hold it. A pool fills one of your plugin's own parameters, or every parameter
 * of the bot of one of your types (2026-11-30). Named by a {@link com.botmaker.plugin.api.PoolHolder}.
 *
 * <pre>{@code
 * public static final PluginPool<Instance> INSTANCES = PluginPool.fills(SdkValues.INSTANCE)
 *         .from(SdkPools::instances)            // this PC's instances, from hostValues()
 *         .narrowedBy(SdkPools::linked)         // those the row's earlier picks leave
 *         .offering(SdkPools::offers);          // "Create 2 instances"
 *
 * public static final PluginPool<GoogleAccount> ACCOUNTS = PluginPool.fills(GoogleAccount.class)
 *         .from(SdkPools::googleAccounts);      // every GoogleAccount parameter the bot declares
 * }</pre>
 *
 * <p><b>The bot writes nothing.</b> A bot's own pool is Java in its {@code @Pools} class
 * ({@link com.botmaker.bot.pools.Pool}); yours is this declaration, and the parameter stays the single
 * run's value the bot already has. With one run nothing is dealt and that value is used.
 *
 * <p><b>Every candidate is a value the host can write</b>: of the pool's type, written by the types your
 * plugin declares, as a parameter's own value is. The host deals each run one, holds it for every bot on this PC
 * while the run lives, and hands it to the run as that parameter's value.
 *
 * <p><b>The host calls these when it deals</b>, with or without a bot open and with no JavaFX, on a thread of its
 * own: read your data of this PC through the {@link StudioServices#hostValues()} handed in, start nothing, and
 * answer fast. A call that throws fails the dealing with your plugin named, and no run starts.
 *
 * <p>Immutable: every step returns a new pool. Keep each in a {@code static final} field; there is no public
 * constructor.
 *
 * @param <T> the class of the values dealt
 */
public final class PluginPool<T> {

    /** Gives a pool's candidates: every value this PC has for the parameter, free or not, in the order to deal. */
    @FunctionalInterface
    public interface Candidates<T> {

        /**
         * The candidates now. {@code null} reads as none; a {@code null} element, one given twice and one that is
         * not of the pool's type are dropped.
         *
         * @param services the host's services; {@link StudioServices#hostValues()} is your data of this PC
         */
        List<T> candidates(StudioServices services);
    }

    /** Leaves, of a pool's candidates, those that go with what the row already holds. */
    @FunctionalInterface
    public interface Narrowing<T> {

        /**
         * The candidates that can join a row holding {@code picks}, in the order to try them. Anything answered
         * that is not one of {@code candidates} is dropped; {@code null} reads as none, which sends the dealing
         * back to try another pick before this pool.
         *
         * @param candidates what {@link Candidates} gave, less what other live runs hold
         * @param picks      what the row was dealt before this pool
         * @param services   the host's services
         */
        List<T> left(List<T> candidates, Picks picks, StudioServices services);
    }

    /** Gives the ways to have more candidates, when fewer runs can start than were asked for. */
    @FunctionalInterface
    public interface Offers {

        /**
         * The offers for {@code shortfall}, the likeliest first; none when nothing more fits on this PC. Asking
         * changes nothing: an offer acts only when the user picks it.
         */
        List<PoolOffer> offers(Shortfall shortfall, StudioServices services);
    }

    /**
     * What one row was dealt before a pool: the picks of the pools ahead of it. Plugins' pools are dealt before the
     * bot's, a plugin's after those of the plugins it depends on, and a plugin's own in the order it names them.
     * Implemented by the host.
     */
    public interface Picks {

        /** A row with no pick yet. */
        Picks NONE = new Picks() {
            @Override
            public <V> Optional<V> of(ManagedParam<V> parameter) {
                return Optional.empty();
            }
        };

        /**
         * The row's pick for {@code parameter}, yours or one of a plugin yours depends on; empty when no pool
         * ahead of this one fills it.
         */
        <V> Optional<V> of(ManagedParam<V> parameter);
    }

    /** Says how many live runs may hold one candidate at once (2026-11-27). */
    @FunctionalInterface
    public interface Sharing<T> {

        /** As many runs as ask: a candidate with no limit, such as a desktop several games play on. */
        int ANY = Integer.MAX_VALUE;

        /** How many runs may hold {@code candidate}; under {@code 1} reads as {@code 1}, {@link #ANY} as no limit. */
        int runs(T candidate);
    }

    /**
     * Says what else a run dealt one candidate holds (2026-11-27; {@link Lock}s since 2026-12-04), a candidate shared
     * or not. A desktop several games play on is shared, but its mouse goes to one run that takes it over:
     * {@code .claiming((place, services) -> takesOver(services) ? List.of(Lock.alone(Scope.of(HostAxis.POINTER, pc)))
     * : List.of())}.
     */
    @FunctionalInterface
    public interface Claiming<T> {

        /**
         * The locks a run dealt {@code candidate} holds, none for most. The host deals the candidate only while every
         * lock has room: fewer live runs hold it, with the rows of the same dealing, than its capacity. The run then
         * holds them from its start, so its own {@link RunLocks#take} of one is granted.
         *
         * @param services the host's services, of the bot being started
         */
        List<Lock> locks(T candidate, StudioServices services);
    }

    /**
     * Says what the user should know about a row that was dealt a candidate (2026-11-27): words the Runs window shows on
     * that row with ⚠, such as {@code "MEmu_1 last read other@gmail.com; main signs in with main@gmail.com"}. A note
     * never changes what is dealt; leave a candidate out by {@link Narrowing} instead.
     *
     * <p>Asked for every element of every row dealt, while the host holds this PC's runs still: read only your data of
     * this PC, never a device, and answer fast. One line; line breaks read as spaces.
     */
    @FunctionalInterface
    public interface Noting<T> {

        /**
         * The words for a row dealt {@code candidate}; {@code null} or blank for none, as for most.
         *
         * @param picks    what the row was dealt before this pool
         * @param services the host's services
         */
        String note(T candidate, Picks picks, StudioServices services);
    }

    /**
     * Says what the user reads for a candidate where one is picked by hand (2026-12-28), such as a parameter on the
     * phone: {@code "MEmu_1 on this PC"}. Asked for every candidate of the list, with no JavaFX: answer fast, and
     * start nothing.
     */
    @FunctionalInterface
    public interface Saying<T> {

        /** The words for {@code candidate}, one line; {@code null} or blank reads as none. Never a secret. */
        String words(T candidate);
    }

    /** How far a pool falls short of the runs asked for. Implemented by the host. */
    public interface Shortfall {

        /** How many runs were asked for. */
        int asked();

        /** How many more of this pool's candidates those runs need: at least one. */
        int missing();
    }

    private final ManagedParam<T> parameter;
    private final Class<T> type;
    private final Candidates<T> candidates;
    private final Narrowing<T> narrowing;
    private final Offers offers;
    private final Sharing<T> sharing;
    private final Claiming<T> claiming;
    private final Noting<T> noting;
    private final boolean lent;
    private final Saying<T> saying;

    private PluginPool(ManagedParam<T> parameter, Class<T> type, Candidates<T> candidates, Narrowing<T> narrowing,
                       Offers offers, Sharing<T> sharing, Claiming<T> claiming, Noting<T> noting, boolean lent,
                       Saying<T> saying) {
        this.saying = saying;
        this.lent = lent;
        this.sharing = sharing;
        this.claiming = claiming;
        this.noting = noting;
        this.parameter = parameter;
        this.type = type;
        this.candidates = candidates;
        this.narrowing = narrowing;
        this.offers = offers;
    }

    /**
     * A pool for {@code parameter}, one your plugin declares among its values. A plugin has one pool a parameter.
     *
     * @throws NullPointerException for no parameter
     */
    public static <T> Steps<T> fills(ManagedParam<T> parameter) {
        Objects.requireNonNull(parameter, "parameter");
        return new Steps<>(parameter, parameter.type());
    }

    /**
     * A pool for every parameter of the bot's own whose type is exactly {@code type}, one of your plugin's, and which
     * changes outside a run (2026-11-30): two such parameters of one run are dealt different candidates. A called
     * bot's parameter takes its caller's value instead. A plugin has one pool a type.
     *
     * @param type a primitive reads as its box
     * @throws NullPointerException for no type
     */
    public static <T> Steps<T> fills(Class<T> type) {
        Objects.requireNonNull(type, "type");
        @SuppressWarnings("unchecked")
        Class<T> boxed = (Class<T>) MethodType.methodType(type).wrap().returnType();
        return new Steps<>(null, boxed);
    }

    /** After {@link #fills}: where the candidates come from. */
    public static final class Steps<T> {

        private final ManagedParam<T> parameter;
        private final Class<T> type;

        private Steps(ManagedParam<T> parameter, Class<T> type) {
            this.parameter = parameter;
            this.type = type;
        }

        /**
         * The candidates, asked each time the host deals: {@code .from(SdkPools::instances)}.
         *
         * @throws NullPointerException for none
         */
        public PluginPool<T> from(Candidates<T> candidates) {
            return new PluginPool<>(parameter, type, Objects.requireNonNull(candidates, "candidates"), null, null,
                    null, null, null, false, null);
        }
    }

    /**
     * This pool, its candidates narrowed by what the row already holds. Without it every free candidate goes with
     * any row.
     *
     * @throws NullPointerException for none
     */
    public PluginPool<T> narrowedBy(Narrowing<T> narrowing) {
        return new PluginPool<>(parameter, type, candidates, Objects.requireNonNull(narrowing, "narrowing"), offers,
                sharing, claiming, noting, lent, saying);
    }

    /**
     * This pool, with ways to have more candidates. Without it the host says how many are missing and offers
     * nothing.
     *
     * @throws NullPointerException for none
     */
    public PluginPool<T> offering(Offers offers) {
        return new PluginPool<>(parameter, type, candidates, narrowing, Objects.requireNonNull(offers, "offers"),
                sharing, claiming, noting, lent, saying);
    }

    /**
     * This pool, some of its candidates held by several live runs at once: {@code .sharing(place -> place.isDesktop()
     * ? Sharing.ANY : 1)} for a desktop many runs play on. Without it each candidate goes to one run.
     *
     * @throws NullPointerException for none
     */
    public PluginPool<T> sharing(Sharing<T> sharing) {
        return new PluginPool<>(parameter, type, candidates, narrowing, offers,
                Objects.requireNonNull(sharing, "sharing"), claiming, noting, lent, saying);
    }

    /**
     * This pool, a run dealt some candidates holding locks beside them ({@link Claiming}). Without it a candidate
     * holds nothing else.
     *
     * @throws NullPointerException for none
     */
    public PluginPool<T> claiming(Claiming<T> claiming) {
        return new PluginPool<>(parameter, type, candidates, narrowing, offers, sharing,
                Objects.requireNonNull(claiming, "claiming"), noting, lent, saying);
    }

    /**
     * This pool, a row dealt a candidate shown with the words {@link Noting} gives: {@code .noting(SdkPools::why)}.
     * Without it no row carries a note.
     *
     * @throws NullPointerException for none
     */
    public PluginPool<T> noting(Noting<T> noting) {
        return new PluginPool<>(parameter, type, candidates, narrowing, offers, sharing, claiming,
                Objects.requireNonNull(noting, "noting"), lent, saying);
    }

    /**
     * This pool, its pick lent to every bot the run calls (2026-12-09): a called bot that declares the same parameter
     * runs on the caller's pick, over any value its top keeps for it; only the call's own set comes after. For what a
     * called bot must share with its caller, such as where it plays. Without it a called bot has the pick only while
     * nothing it keeps says otherwise. A pool for a type ({@link #fills(Class)}) is never lent: a called bot's own
     * parameters of the type are each dealt their own pick, and this step changes nothing there.
     */
    public PluginPool<T> lentToCalls() {
        return new PluginPool<>(parameter, type, candidates, narrowing, offers, sharing, claiming, noting, true, saying);
    }

    /**
     * This pool, its candidates listed by the words {@link Saying} gives: {@code .saying(PoolWords::place)}. Without it
     * a host shows the Java the candidate is written as. The words are for reading only: what is picked is written into
     * the bot as the value itself.
     *
     * @throws NullPointerException for none
     */
    public PluginPool<T> saying(Saying<T> saying) {
        return new PluginPool<>(parameter, type, candidates, narrowing, offers, sharing, claiming, noting, lent,
                Objects.requireNonNull(saying, "saying"));
    }

    /** Whether this pool's pick is lent to the bots the run calls ({@link #lentToCalls}). */
    public boolean isLentToCalls() {
        return lent;
    }

    /**
     * The note on a row dealt {@code candidate} after {@code picks}, as the host reads it: empty without a
     * {@link #noting}, and for a {@code null} or blank answer; else the words on one line, each run of white space one
     * space. A noting that throws is not caught: the host fails the dealing with your plugin named.
     */
    public Optional<String> noteOn(T candidate, Picks picks, StudioServices services) {
        if (noting == null) return Optional.empty();
        return oneLine(noting.note(candidate, picks == null ? Picks.NONE : picks, services));
    }

    /**
     * What the user reads for {@code candidate}, as the host reads it: empty without a {@link #saying}, and for a
     * {@code null} or blank answer; else the words on one line. A saying that throws is not caught: the host says that
     * the choices could not be read, with your plugin named.
     */
    public Optional<String> said(T candidate) {
        return saying == null ? Optional.empty() : oneLine(saying.words(candidate));
    }

    private static Optional<String> oneLine(String words) {
        return words == null || words.isBlank() ? Optional.empty()
                : Optional.of(words.strip().replaceAll("\\s+", " "));
    }

    /**
     * The locks a run dealt {@code candidate} holds, as the host reads them: none without a {@link #claiming}; else
     * what it answers, each once, {@code null} dropped. A claiming that throws is not caught: the host fails the
     * dealing with your plugin named, as it does for the candidates.
     */
    public List<Lock> locksWith(T candidate, StudioServices services) {
        if (claiming == null) return List.of();
        List<Lock> locks = claiming.locks(candidate, services);
        if (locks == null) return List.of();
        return locks.stream().filter(Objects::nonNull).distinct().toList();
    }

    /**
     * How many live runs may hold {@code candidate} at once, as the host reads it: {@code 1} without a
     * {@link #sharing}; else what it answers, {@code 1} for an answer under one or for a sharing that throws.
     */
    public int sharedBy(T candidate) {
        if (sharing == null) return 1;
        try {
            return Math.max(1, sharing.runs(candidate));
        } catch (RuntimeException | LinkageError e) {
            return 1;
        }
    }

    /** The plugin's parameter the pool fills; empty for a pool that fills a {@link #type() type}. */
    public Optional<ManagedParam<T>> parameter() {
        return Optional.ofNullable(parameter);
    }

    /** The class of the values dealt: the parameter's, or the type the pool fills. */
    public Class<T> type() {
        return type;
    }

    /** What {@link Candidates} gives now, as the host reads it: of the pool's type, each once, none null. */
    public List<T> candidates(StudioServices services) {
        return sound(candidates.candidates(services), null);
    }

    /**
     * Those of {@code candidates} that go with {@code picks}, as the host reads them: all of them, in their order,
     * without a {@link #narrowedBy narrowing}; else what it answers, less anything that is no candidate.
     */
    public List<T> left(List<T> candidates, Picks picks, StudioServices services) {
        List<T> given = sound(candidates, null);
        if (narrowing == null) return given;
        return sound(narrowing.left(given, picks == null ? Picks.NONE : picks, services), given);
    }

    /** The offers for {@code shortfall}, none null: empty without {@link #offering}. */
    public List<PoolOffer> offers(Shortfall shortfall, StudioServices services) {
        if (offers == null) return List.of();
        List<PoolOffer> offered = offers.offers(Objects.requireNonNull(shortfall, "shortfall"), services);
        return offered == null ? List.of() : offered.stream().filter(Objects::nonNull).toList();
    }

    /** {@code answered} as values of the pool's type, each once, and only those {@code among} holds, if any. */
    private List<T> sound(List<T> answered, List<T> among) {
        if (answered == null) return List.of();
        Set<T> allowed = among == null ? null : new HashSet<>(among);
        LinkedHashSet<T> kept = new LinkedHashSet<>();
        for (Object one : new ArrayList<Object>(answered)) {
            T typed = type.isInstance(one) ? type.cast(one) : null;
            if (typed != null && (allowed == null || allowed.contains(typed))) kept.add(typed);
        }
        return List.copyOf(kept);
    }

    @Override
    public String toString() {
        return "PluginPool[" + (parameter == null ? "type " + type.getName() : parameter.id()) + "]";
    }
}
