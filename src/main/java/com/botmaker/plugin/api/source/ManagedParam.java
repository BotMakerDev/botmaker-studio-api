// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.source;

import com.botmaker.bot.params.Param;
import com.botmaker.plugin.api.value.Ref;

import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.function.Predicate;

/**
 * A parameter of your plugin's, kept as a method of a {@code @Param} group in the bot, whose value the person running
 * it sets: {@code @SdkValue(SdkValue.Id.DO_SETUP) @Param.Shown(…) public boolean doSetup() { return true; }}. The host
 * writes the method when the group lacks it, and puts back what its {@code @Param.Shown} says when it differs from the
 * plugin's; its name and type stay as the bot has them. What it returns is the starting value, and the value of a run
 * is edited like any parameter's, in the Parameters window and the Runner. The bot calls the method itself, so nothing
 * is claimed at run time. Declared with {@link ManagedValue#param}.
 *
 * @param <T> the class the method returns, boxed when it is a primitive
 */
public final class ManagedParam<T> extends ManagedValue<T> {

    private final Type form;
    private final T initial;
    private final String description;
    private final Predicate<? super ParamScope> applies;

    private ManagedParam(Key key, String holder, Class<T> type, Type form, T initial, String description,
                         Predicate<? super ParamScope> applies, String reason) {
        super(key, holder, type, reason);
        this.form = form;
        this.initial = initial;
        this.description = description;
        this.applies = applies;
    }

    /**
     * The whole type the method returns, which {@link #type()} cannot say: {@code Set<Class<? extends Outcome>>},
     * {@code boolean}.
     */
    public Type form() {
        return form;
    }

    /** What the method first returns; null is written as its type's fresh value. */
    public T initial() {
        return initial;
    }

    /** Its {@code @Param.Shown(description)}: the line beside it. */
    public String description() {
        return description;
    }

    /**
     * Whether it applies to the bot {@code scope} reads: true without a condition, and for one whose condition
     * throws. What the host asks before writing the method or listing it.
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

    /** After {@link Steps#in}: the parameter's type and first value. */
    public static final class TypeStep {

        private final Key key;
        private final String holder;

        private TypeStep(Key key, String holder) {
            this.key = key;
            this.holder = holder;
        }

        /**
         * A parameter of the type {@code initial}'s method returns — generic arguments included, which a class
         * literal cannot say — starting as what it returns. The method is called once, here.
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

    /** After {@link TypeStep#startsAs}: what the parameter's {@code @Param.Shown} says. */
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
                    description == null ? "" : description, null, null));
        }
    }

    /** After {@link ShownStep#shown}: a condition, if any, then the sentence shown on a refused edit. */
    public static final class ConditionStep<T> {

        private final ManagedParam<T> shown;

        private ConditionStep(ManagedParam<T> shown) {
            this.shown = shown;
        }

        /**
         * This parameter, declared only while {@code applies} holds: {@code .when(scope -> scope.value(SETTINGS)
         * .map(s -> s.runIn() == Where.VM).orElse(false))}. The condition reads the bot's other values of this plugin
         * through the {@link ParamScope}, and anything about the computer — its system, what is installed — from the
         * plugin's own code. While it does not hold, the host neither writes the method into a bot that lacks it nor
         * lists it in the Parameters window or the Runner; a method already written stays, as the bot's Java.
         *
         * <p>So <b>the bot's own code must not read a conditional parameter by name</b>: on a bot whose condition
         * never held, the method is not there. The plugin's runtime reads it by its mark, and a missing one is its
         * initial value.
         *
         * <p>A condition that throws counts as holding: a parameter shown that need not be costs less than one hidden
         * that should not be.
         *
         * @throws IllegalArgumentException for no condition
         */
        public ConditionStep<T> when(Predicate<? super ParamScope> applies) {
            if (applies == null) throw new IllegalArgumentException("when needs a condition");
            return new ConditionStep<>(shown.with(applies, null));
        }

        /** What owns this parameter and where to change it instead. */
        public ManagedParam<T> because(String reason) {
            return shown.with(shown.applies, requireText(reason, "reason"));
        }
    }

    private ManagedParam<T> with(Predicate<? super ParamScope> applies, String reason) {
        return new ManagedParam<>(key(), holder(), type(), form, initial, description, applies, reason);
    }
}
