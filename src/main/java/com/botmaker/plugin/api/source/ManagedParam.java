// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.source;

import com.botmaker.bot.params.Param;
import com.botmaker.plugin.api.value.Ref;

import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A parameter of your plugin's, kept as a {@code @Param} field in the bot that the person running it sets:
 * {@code @SdkValue(SdkValue.Id.DO_SETUP) @Param(…) public static boolean doSetup = true;}. The host writes the field
 * when the holder lacks it and keeps its declaration (name, type, annotations) the plugin's; its value is edited like
 * any parameter's, in the Parameters window and the Runner. The bot reads the field itself, so nothing is claimed at
 * run time. Declared with {@link ManagedValue#param}.
 *
 * @param <T> the field's class, boxed when it is a primitive
 */
public final class ManagedParam<T> extends ManagedValue<T> {

    private final Type form;
    private final T initial;
    private final String description;
    private final Predicate<? super ParamScope> applies;
    private final boolean followsCaller;
    private final Method applier;

    private ManagedParam(Key key, String holder, Class<T> type, Type form, T initial, String description,
                         Predicate<? super ParamScope> applies, boolean followsCaller, String reason,
                         Method applier) {
        super(key, holder, type, reason);
        this.applier = applier;
        this.form = form;
        this.initial = initial;
        this.description = description;
        this.applies = applies;
        this.followsCaller = followsCaller;
    }

    /**
     * Whether a bot another bot calls takes this parameter's value from its caller: what
     * {@link ConditionStep#followsCaller} says.
     */
    public boolean followsCaller() {
        return followsCaller;
    }

    /**
     * The plugin's method that takes this parameter's value for a run, {@link ConditionStep#appliedBy} says; empty
     * when the plugin reads the parameter itself.
     */
    public Optional<Method> applier() {
        return Optional.ofNullable(applier);
    }

    /**
     * The field's whole type, which {@link #type()} cannot say: {@code Set<Class<? extends Outcome>>},
     * {@code boolean}.
     */
    public Type form() {
        return form;
    }

    /** What the field is first set to; null is written as {@code null}. */
    public T initial() {
        return initial;
    }

    /** Its {@code @Param(description)}: the line beside it. */
    public String description() {
        return description;
    }

    /**
     * Whether it applies to the bot {@code scope} reads: true without a condition, and for one whose condition
     * throws. What the host asks before writing the field or listing it.
     */
    public boolean appliesIn(ParamScope scope) {
        if (applies == null) return true;
        try {
            return applies.test(scope == null ? ParamScope.NONE : scope);
        } catch (RuntimeException | LinkageError unreadable) {
            return true;
        }
    }

    /**
     * After {@link ManagedValue#param}: the group the parameter is in.
     *
     * @param <H> the holder enum the id enum names
     */
    public static final class Steps<H extends Enum<H>> {

        private final Key key;

        Steps(Key key) {
            this.key = key;
        }

        /**
         * In the group {@code holder} stands for — {@code SdkValue.Holder.SDK}, the class {@code Sdk} — which the host
         * writes the parameter into, or creates.
         *
         * @throws IllegalArgumentException when a constant of {@code holder}'s enum is not UPPER_SNAKE, or two name
         *                                  classes that differ only by case
         */
        public TypeStep in(H holder) {
            return new TypeStep(key, holderName(key, holder));
        }
    }

    /** After {@link Steps#in}: the field's type and first value. */
    public static final class TypeStep {

        private final Key key;
        private final String holder;

        private TypeStep(Key key, String holder) {
            this.key = key;
            this.holder = holder;
        }

        /**
         * A field of the type {@code initial}'s method returns — generic arguments included, which a class
         * literal cannot say — first set to what it returns. The method is called once, here.
         *
         * @param initial a method reference to a {@code static} method of no argument —
         *                {@code SdkParams::skip}, returning {@code Set<Class<? extends Outcome>>}
         * @throws IllegalArgumentException when {@code initial} is no method reference, or it returns nothing
         */
        public <T> ShownStep<T> startsAs(Ref.Of0<T> initial) {
            if (!(Ref.resolve(initial) instanceof Method method) || method.getReturnType() == void.class) {
                throw new IllegalArgumentException(key.id() + ": startsAs names a method returning the value");
            }
            @SuppressWarnings("unchecked")
            Class<T> type = (Class<T>) MethodType.methodType(method.getReturnType()).wrap().returnType();
            return new ShownStep<>(key, holder, type, method.getGenericReturnType(), initial.call());
        }
    }

    /** After {@link TypeStep#startsAs}: what the field's {@code @Param} says. */
    public static final class ShownStep<T> {

        private final Key key;
        private final String holder;
        private final Class<T> type;
        private final Type form;
        private final T initial;

        private ShownStep(Key key, String holder, Class<T> type, Type form, T initial) {
            this.key = key;
            this.holder = holder;
            this.type = type;
            this.form = form;
            this.initial = initial;
        }

        /**
         * The line beside it; {@code null} says nothing. Every parameter is the user's, in the Parameters window
         * and the Runner alike: a visibility went on 2026-11-22.
         *
         * <p>No heading (2026-11-05): the Parameters window lists the parameter under its group, the class
         * {@link Steps#in} names, so a plugin that wants two headings declares two holders.
         */
        public ConditionStep<T> shown(String description) {
            return new ConditionStep<>(new ManagedParam<>(key, holder, type, form, initial,
                    description == null ? "" : description, null, false, null, null));
        }
    }

    /** After {@link ShownStep#shown}: a condition, if any, then the sentence shown on a refused edit. */
    public static final class ConditionStep<T> {

        private final ManagedParam<T> shown;

        private ConditionStep(ManagedParam<T> shown) {
            this.shown = shown;
        }

        /**
         * This parameter taken from the caller when another bot calls this one (2026-11-30): a called bot that has it
         * runs with the value its caller's run has — where it plays, say — instead of its starting value. A caller
         * without this parameter changes nothing, and a bot run alone reads its own. Leave it off a value that is the
         * called bot's own, such as what it launches.
         */
        public ConditionStep<T> followsCaller() {
            return new ConditionStep<>(shown.with(shown.applies, true, null));
        }

        /**
         * This parameter, declared only while {@code applies} holds: {@code .when(scope -> scope.value(SETTINGS)
         * .map(s -> s.runIn() == Where.VM).orElse(false))}. The condition reads the bot's other values of this plugin
         * through the {@link ParamScope}, and anything about the computer — its system, what is installed — from the
         * plugin's own code. While it does not hold, the host neither writes the field into a bot that lacks it nor
         * lists it in the Parameters window or the Runner; a field already written stays, as the bot's Java.
         *
         * <p>So <b>the bot's own code must not read a conditional parameter by name</b>: on a bot whose condition
         * never held, the field is not there. The plugin's runtime reads it by its mark, and a missing one is its
         * initial value.
         *
         * <p>A condition that throws counts as holding: a parameter shown that need not be costs less than one hidden
         * that should not be.
         *
         * @throws IllegalArgumentException for no condition
         */
        public ConditionStep<T> when(Predicate<? super ParamScope> applies) {
            if (applies == null) throw new IllegalArgumentException("when needs a condition");
            return new ConditionStep<>(shown.with(applies, shown.followsCaller, null));
        }

        /**
         * The plugin's own method that takes this parameter's value for a run, {@code InstalledGame::usePlace}: a
         * {@code static} method of one argument, which the plugin's runtime calls once with the run's value before the
         * bot's {@code main}. The value is the run's, not the declaration's default: what the user stored, what a pool
         * dealt, what the caller handed on or set. Without it the plugin reads the parameter itself.
         *
         * @throws IllegalArgumentException when {@code applier} is no method reference
         */
        public ConditionStep<T> appliedBy(Ref.Void1<T> applier) {
            if (!(Ref.resolve(applier) instanceof Method method) || method.getParameterCount() != 1) {
                throw new IllegalArgumentException(shown.key().id() + ": appliedBy names a method of one argument");
            }
            return new ConditionStep<>(shown.with(shown.applies, shown.followsCaller, null, method));
        }

        /** What owns this parameter and where to change it instead. */
        public ManagedParam<T> because(String reason) {
            return shown.with(shown.applies, shown.followsCaller, requireText(reason, "reason"), shown.applier);
        }
    }

    private ManagedParam<T> with(Predicate<? super ParamScope> applies, boolean followsCaller, String reason) {
        return with(applies, followsCaller, reason, applier);
    }

    private ManagedParam<T> with(Predicate<? super ParamScope> applies, boolean followsCaller, String reason,
                                 Method applier) {
        return new ManagedParam<>(key(), holder(), type(), form, initial, description, applies, followsCaller, reason,
                applier);
    }
}
