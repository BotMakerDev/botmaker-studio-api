// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.source;

import com.botmaker.plugin.api.managed.HostHolder;
import com.botmaker.plugin.api.managed.ManagedId;
import com.botmaker.plugin.api.managed.ManagedMarker;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * A value your plugin keeps in the bot's own Java: Studio writes it into a class of the bot's, finds it again by
 * your plugin's mark, and stops the canvas from editing it any other way than yours.
 *
 * <p><b>Pick the shape by who changes the value</b>; each entry point walks you through its steps, and each shape
 * is its own type:
 *
 * <table>
 *   <caption>The three shapes</caption>
 *   <tr><th>Who changes it</th><th>Declare with</th><th>You get</th><th>In the bot</th></tr>
 *   <tr><td>the person running the bot, in the Runner or the Parameters window</td><td>{@link #param}</td>
 *       <td>{@link ManagedParam}</td><td>{@code @Param.Shown public boolean doSetup() { return true; }}</td></tr>
 *   <tr><td>a window of your plugin, one value</td><td>{@link #method}</td><td>{@link ManagedMethod}</td>
 *       <td>{@code public static BotSettings settings() { return …; }}</td></tr>
 *   <tr><td>a window of your plugin, a set the user grows</td><td>{@link #openSet}</td>
 *       <td>{@link ManagedOpenSet}</td><td>a class of constants, an enum, a class of enums or of classes</td></tr>
 * </table>
 *
 * <p>No window of your own yet? Declare a parameter: Studio writes it when a bot adds your plugin, and its
 * Parameters window edits it with your type's editor.
 *
 * <p><b>The mark.</b> Every managed value is named by a constant of an enum nested in an annotation of your
 * plugin's, meta-annotated {@link ManagedMarker} — {@code @SdkValue(SdkValue.Id.SETTINGS)} — so javac checks the id.
 * The bot carries the annotation, so it reaches the bot through your plugin at {@code compile}. The declaration
 * refuses a mark without {@code RUNTIME} retention, whose {@code @Target} leaves out where the shape puts it, or
 * whose {@code value()} is not that enum.
 *
 * <p><b>Declare each one once, as a {@code public static final} field</b>, and use the field everywhere: the
 * plugin's {@code .values(YourValues.class)} collects it, its runtime half claims it
 * ({@link com.botmaker.plugin.api.managed.ManagedValues#claim}), and its window opens it
 * ({@link PluginValues}). {@link #type()} lets each of them read a {@code T} without a cast.
 *
 * <p><b>Where it goes.</b> {@code .in(SdkValue.Holder.SDK)} names the bot's class that holds it by a constant of the
 * holder enum your id enum names ({@link ManagedId}), so javac refuses another plugin's holder. The class is the
 * bot's and your plugin never compiles against it, so an UPPER_SNAKE constant stands for it: {@code SDK} for
 * {@code Sdk}, {@code LAUNCH_TARGETS} for {@code LaunchTargets}. A bot without one gets it in
 * {@code plugins/<groupId>/<artifactId>/}, or {@code params/<groupId>/<artifactId>/} for a parameter's group: your
 * plugin's coordinate, each part spelled as one package name.
 *
 * <p>Plain data, like every other contribution: a host reads the id as text and matches it itself, so no plugin
 * code runs while a file is drawn. Only the steps build one, so a new part is a new step and never a changed
 * constructor.
 *
 * @param <T> the value's class; for an open set, the class of each member
 */
public abstract sealed class ManagedValue<T> permits ManagedMethod, ManagedParam, ManagedOpenSet {

    /**
     * The id, the binary name of the plugin's marker annotation, and whether the id enum's holder enum is a
     * {@link HostHolder}.
     */
    record Key(String id, String marker, boolean host) {

        static Key of(Enum<?> constant, ElementType on) {
            if (constant == null) throw new IllegalArgumentException("A managed value needs an id");
            return new Key(idOf(constant), markerOf(constant, on), onHost(constant.getDeclaringClass()));
        }

        /**
         * Whether {@code type} reaches {@code ManagedId<H>}, directly or through interfaces of its own, with an
         * {@code H} that is a {@link HostHolder}. An {@code H} left a type variable reads as false;
         * {@link #holderName} then refuses the host holder given to {@code in}, so a value is never misfiled.
         */
        private static boolean onHost(Class<?> type) {
            for (Type each : type.getGenericInterfaces()) {
                if (each instanceof ParameterizedType named && named.getRawType() == ManagedId.class) {
                    return named.getActualTypeArguments()[0] instanceof Class<?> holders
                            && HostHolder.class.isAssignableFrom(holders);
                }
                Type raw = each instanceof ParameterizedType named ? named.getRawType() : each;
                if (raw instanceof Class<?> parent && ManagedId.class.isAssignableFrom(parent) && onHost(parent)) {
                    return true;
                }
            }
            return false;
        }
    }

    private final Key key;
    private final String holder;
    private final Class<T> type;
    private final String reason;

    ManagedValue(Key key, String holder, Class<T> type, String reason) {
        this.key = key;
        this.holder = holder;
        this.type = type;
        this.reason = reason;
    }

    Key key() {
        return key;
    }

    /**
     * <b>A parameter of your plugin's</b>: a method of a {@code @Param} group in the bot, whose value the person
     * running it sets, and which your plugin's runtime reads by its mark — {@code Bot.run(Sdk.class)} reads
     * {@code Running.doSetup()}:
     *
     * <pre>{@code
     * public static final ManagedParam<Boolean> DO_SETUP = ManagedValue.param(SdkValue.Id.DO_SETUP)
     *         .in(SdkValue.Holder.RUNNING)            // its group, the class Running: the window's heading
     *         .startsAs(SdkParams::doSetup)           // its type, and the value a written parameter starts as
     *         .shown("Set the game up first")
     *         .because("The SDK reads this parameter. Change its value in the Runner or Project ▸ Parameters.");
     * }</pre>
     *
     * <p>The parameter is a method of the plugin's group (2026-11-04): the {@code @Param} class named
     * {@code in(…)}, which the host writes in the bot's {@code params/<groupId>/<artifactId>/} folder. The method is
     * named after
     * the id, camel-cased — {@code DO_SETUP} is {@code doSetup} — and marked with it,
     * {@code @SdkValue(SdkValue.Id.DO_SETUP) @Param.Shown(…) public boolean doSetup() { return true; }}. The host
     * appends it to the group whenever the group lacks a method carrying the id, and never lets the Parameters
     * window rename, retype or remove it: only what it returns is the user's.
     *
     * @throws IllegalArgumentException when the enum is not nested in such an annotation, its {@code @Target}
     *                                  leaves out methods, or its holder enum is a {@link HostHolder}: a parameter is
     *                                  a bot's user's, never this PC's
     */
    public static <H extends Enum<H>, I extends Enum<I> & ManagedId<H>> ManagedParam.Steps<H> param(I id) {
        Key key = Key.of(id, ElementType.METHOD);
        if (key.host()) {
            throw new IllegalArgumentException(key.id() + ": a parameter is the bot's user's, so its holder cannot be "
                    + "a HostHolder; declare this PC's value with method or openSet");
        }
        return new ManagedParam.Steps<>(key);
    }

    /**
     * <b>One value a window of your plugin edits</b>: a method in the bot marked with the id, whose one
     * {@code return} the host rewrites — {@code @SdkValue(SdkValue.Id.SETTINGS)}:
     *
     * <pre>{@code
     * public static final ManagedMethod<BotSettings> SETTINGS = ManagedValue.method(SdkValue.Id.SETTINGS)
     *         .in(SdkValue.Holder.SDK)                // the class that holds it | .openedOnly()
     *         .holds(BotSettings.class, BotSettings.DEFAULTS) // what it returns, and what a created one starts as
     *         .because("These are the bot's settings. Change them in ⚙ Bot Settings.");
     * }</pre>
     *
     * @throws IllegalArgumentException when the enum is not nested in such an annotation
     */
    public static <H extends Enum<H>, I extends Enum<I> & ManagedId<H>> ManagedMethod.Steps<H> method(I id) {
        return new ManagedMethod.Steps<>(Key.of(id, ElementType.METHOD));
    }

    /**
     * <b>A set the user grows through a window of your plugin</b>: a class of the bot's marked with the id —
     * {@code @SdkValue(SdkValue.Id.PICTURES)} — whose members the rest of the bot names, created empty. The next
     * step picks what a member is ({@link ManagedOpenSet} lists the four):
     *
     * <pre>{@code
     * public static final ManagedOpenSet.OfConstants<ImageTemplate> PICTURES = ManagedValue.openSet(SdkValue.Id.PICTURES)
     *         .of(ImageTemplate.class)                // the class of each constant
     *         .in(SdkValue.Holder.PICTURES)
     *         .because("Picture constants are managed in 🖼 Manage Pictures.");
     *
     * public static final ManagedOpenSet.EnumGroups<Stage> STAGES = ManagedValue.openSet(FarmValue.Id.STAGES)
     *         .ofEnumGroups(Stage.class, FarmConstants::stage)  // enums nested in the holder: enum Forest { ENTRY }
     *         .groupedAs(Area.class, FarmConstants::area)
     *         .in(FarmValue.Holder.STAGES)
     *         .because("Stages are managed in 🧭 Stages.");
     *
     * public static final ManagedClasses<Screen> SCREEN_MAP = ManagedValue.openSet(SdkValue.Id.SCREEN_MAP)
     *         .ofClasses(Screen.class)                      // classes nested in the holder: class Market extends Screen
     *         .fields(Input.class, BotConstants::input)     // their fields: Screens.MARKET.beerBuy
     *         .setup(Screen::setup)                         // the method each overrides with one return
     *         .referredToAs(BotConstants::screen)
     *         .in(SdkValue.Holder.SCREENS)
     *         .because("The screen map is managed in 🗺 Screens.");
     * }</pre>
     *
     * @throws IllegalArgumentException when the enum is not nested in a {@link ManagedMarker} annotation
     */
    public static <H extends Enum<H>, I extends Enum<I> & ManagedId<H>> ManagedOpenSet.Steps<H> openSet(I id) {
        return new ManagedOpenSet.Steps<>(Key.of(id, ElementType.TYPE));
    }

    /** The id: {@link #idOf} its constant — {@code "com.botmaker.sdk.api.bot.SdkValue$Id.SETTINGS"}. */
    public String id() {
        return key.id();
    }

    /**
     * The binary name of the plugin's {@link ManagedMarker} annotation a bot marks this value with —
     * {@code "com.botmaker.sdk.api.bot.SdkValue"}.
     */
    public String marker() {
        return key.marker();
    }

    /**
     * The id of a typed value: the binary name of {@code constant}'s enum, a dot, and the constant's name —
     * {@code "com.botmaker.sdk.api.bot.SdkValue$Id.SETTINGS"}. The enum's name is the <b>binary</b> one, with
     * {@code $} before a nested class: a host reading a bot's annotation off JDT takes the constant's
     * declaring type's {@code getBinaryName()}, never its {@code getQualifiedName()}, and the runtime reads the
     * same through reflection.
     */
    public static String idOf(Enum<?> constant) {
        return constant.getDeclaringClass().getName() + "." + constant.name();
    }

    /**
     * The binary name of the annotation {@code constant}'s enum is nested in, refused unless that annotation
     * has the shape {@link ManagedMarker} asks for — marked, runtime-retained, placeable {@code on} a method, a
     * field or a type as the value's shape needs, its {@code value()} that enum — checked once, when the plugin
     * declares the value.
     */
    private static String markerOf(Enum<?> constant, ElementType on) {
        Class<?> ids = constant.getDeclaringClass();
        Class<?> marker = ids.getEnclosingClass();
        String where = ids.getName() + "." + constant.name();
        if (marker == null || !marker.isAnnotation() || !marker.isAnnotationPresent(ManagedMarker.class)) {
            throw new IllegalArgumentException(where + ": the enum must be nested in an annotation marked "
                    + "@ManagedMarker");
        }
        Retention retention = marker.getAnnotation(Retention.class);
        if (retention == null || retention.value() != RetentionPolicy.RUNTIME) {
            throw new IllegalArgumentException(where + ": " + marker.getName() + " needs "
                    + "@Retention(RetentionPolicy.RUNTIME), or a bot's runtime never sees it");
        }
        Target target = marker.getAnnotation(Target.class);
        if (target != null && !Arrays.asList(target.value()).contains(on)) {
            throw new IllegalArgumentException(where + ": " + marker.getName() + "'s @Target must include "
                    + "ElementType." + on + ", where a bot puts it");
        }
        try {
            if (marker.getDeclaredMethod("value").getReturnType() != ids) {
                throw new IllegalArgumentException(where + ": " + marker.getName() + ".value() must be "
                        + ids.getSimpleName());
            }
        } catch (NoSuchMethodException none) {
            throw new IllegalArgumentException(where + ": " + marker.getName() + " has no value()");
        }
        return marker.getName();
    }

    /**
     * Whether this is a value of this PC, not of a bot: its id enum names a holder enum that implements
     * {@link HostHolder}. The host keeps it in the plugin's folder of this PC and opens it through
     * {@link com.botmaker.plugin.api.StudioServices#hostValues()} only; {@code pluginValues()} refuses it, and
     * {@code hostValues()} refuses a value for which this is false.
     */
    public boolean onHost() {
        return key.host();
    }

    /** The sentence the host shows when it refuses an edit: what owns this and where to go instead. */
    public String reason() {
        return reason;
    }

    /**
     * The simple name of the bot's class that holds it — {@code "Sdk"}, {@code "Pictures"} — or null for a method
     * value the host may open and never create ({@link ManagedMethod.Steps#openedOnly}).
     */
    public String holder() {
        return holder;
    }

    /**
     * The class of the value — for an open set, of each member; for a parameter, the class its method returns,
     * boxed when it is a primitive.
     */
    public Class<T> type() {
        return type;
    }

    /**
     * {@code value} as this value's type — for an open set, one member's — or null when it is not one: how a
     * sink or a window reads what the host or the bot handed over without writing a cast of its own.
     */
    public T cast(Object value) {
        return type.isInstance(value) ? type.cast(value) : null;
    }

    @Override
    public String toString() {
        return "ManagedValue[" + key.id() + (holder == null ? "" : " in " + holder) + "]";
    }

    /**
     * The last step of a method value or an open set: the sentence shown when the canvas refuses an edit.
     *
     * @param <V> the value it ends in
     */
    public static final class Reason<V> {

        private final Function<String, V> build;

        Reason(Function<String, V> build) {
            this.build = build;
        }

        /** What owns this value and where to change it instead. */
        public V because(String reason) {
            return build.apply(requireText(reason, "reason"));
        }
    }

    static String requireText(String text, String what) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException("A managed value needs a " + what);
        return text;
    }

    /** An UPPER_SNAKE constant, so each holder is one class name and one file. */
    private static final Pattern UPPER_SNAKE = Pattern.compile("[A-Z][A-Z0-9]*(_[A-Z0-9]+)*");

    /**
     * The simple name of the class {@code holder} stands for: each {@code _} part keeps its first character and
     * lowers the rest, so {@code LAUNCH_TARGETS} is {@code LaunchTargets}. Refused unless every constant of its enum is
     * UPPER_SNAKE and no two name classes that differ only by case, because the host writes one file per class.
     */
    static String holderName(Key key, Enum<?> holder) {
        if (holder == null) throw new IllegalArgumentException(key.id() + ": no holder given");
        if (holder instanceof HostHolder != key.host()) {
            throw new IllegalArgumentException(key.id() + ": its id enum must implement ManagedId<"
                    + holder.getDeclaringClass().getSimpleName() + "> naming the holder enum itself, so the host "
                    + "can tell this PC's values from a bot's");
        }
        Map<String, String> seen = new HashMap<>();
        for (Enum<?> each : holder.getDeclaringClass().getEnumConstants()) {
            String other = seen.put(className(key, each).toLowerCase(Locale.ROOT), each.name());
            if (other != null) {
                throw new IllegalArgumentException(key.id() + ": the holders " + other + " and " + each.name()
                        + " name classes that differ only by case");
            }
        }
        return className(key, holder);
    }

    private static String className(Key key, Enum<?> holder) {
        if (!UPPER_SNAKE.matcher(holder.name()).matches()) {
            throw new IllegalArgumentException(key.id() + ": the holder " + holder.getDeclaringClass().getName()
                    + "." + holder.name() + " is not UPPER_SNAKE, as LAUNCH_TARGETS is");
        }
        StringBuilder name = new StringBuilder();
        for (String part : holder.name().split("_")) {
            name.append(part.charAt(0)).append(part.substring(1).toLowerCase(Locale.ROOT));
        }
        return name.toString();
    }

    /** Refuses a missing {@code type}; {@code what} names it: {@code "element type"}. */
    static void requireType(Key key, Class<?> type, String what) {
        if (type == null) throw new IllegalArgumentException(key.id() + ": no " + what + " given");
    }

    /** Calls a plugin's function, a refusal or an answer that is no {@code T} reading as null. */
    T made(Function<String, ?> function, String name) {
        if (function == null || name == null) return null;
        try {
            return cast(function.apply(name));
        } catch (RuntimeException refused) {
            return null;
        }
    }
}
