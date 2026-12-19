// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api;

import com.botmaker.plugin.api.source.ManagedMethod;
import com.botmaker.plugin.api.source.ManagedValue;
import com.botmaker.plugin.api.source.PluginValues.Member;
import com.botmaker.plugin.api.value.Expr;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a plugin's showcase bot holds: the bot the plugin window's <i>Looks like</i> tab draws each type against,
 * so an editor that reads the bot's own files (a picker listing the bot's screens or pictures) has some to read.
 *
 * <p>The host makes the showcase itself, on this computer only: a blank bot on the plugin's local build, which the
 * plugin's author never writes, opens or commits, and which is never published. Binding writes into it what it
 * writes into any new bot; this says what else it holds, by steps, each optional and repeatable, written in order:
 *
 * <pre>{@code
 * final class MyShowcase implements ShowcaseHolder {
 *     public Showcase showcase() {
 *         return Showcase.of()
 *                 .resources("showcase")
 *                 .constant(MyValues.PICTURES, Member.of("CAMP"),
 *                         services -> Expr.call(Picture::new, Expr.of("images/camp.png")))
 *                 .sample(Badge.class, services -> Expr.call(Badge::of, services.constant(Picture.class,
 *                         MyValues.PICTURES, Member.of("CAMP")).orElseThrow()));
 *     }
 * }
 * }</pre>
 *
 * <p>Values cross as {@link Expr}s, never as Java: the host writes each by its grammar, as it writes a value a
 * plugin's window gives it. Each is {@link Built built} only when the host writes the showcase, with the showcase's
 * own services, so a step names a constant an earlier step declared ({@link StudioServices#constant}). A step the host
 * cannot write (a name taken, a value of a type no loaded plugin declares, a build that throws) is left out of the
 * showcase and said, never the plugin's failure.
 *
 * <p>Immutable: each step answers a copy. No public constructor: {@link #of()} is the one way in.
 */
public final class Showcase {

    /**
     * How a step's expression is built, given the showcase's services: a lambda, since nothing names it.
     *
     * @param <T> the class of the value the expression builds
     */
    @FunctionalInterface
    public interface Built<T> {

        /** The expression to write, built when the host writes the showcase. */
        Expr<? extends T> build(StudioServices services);
    }

    /** One thing the showcase holds, in the order the steps named it. */
    public sealed interface Step permits Value, Constant, Group, Sample, Resources {
    }

    /** The showcase's own expression of a method value: {@code value} returns {@code expr} there. */
    public record Value(ManagedMethod<?> value, Built<?> expr) implements Step {
        public Value {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(expr, "expr");
        }
    }

    /** A constant of the open set {@code set} the showcase declares: {@code member = value}. */
    public record Constant(ManagedValue<?> set, Member member, Built<?> value) implements Step {
        public Constant {
            Objects.requireNonNull(set, "set");
            Objects.requireNonNull(member, "member");
            Objects.requireNonNull(value, "value");
        }
    }

    /**
     * A class of the set of classes {@code set} the showcase declares, its constant {@code name} and its setup
     * {@code setup} — what {@link com.botmaker.plugin.api.source.PluginValues#addClass} writes. Its fields are
     * {@link Constant}s naming {@code Member.of(name, field)}.
     */
    public record Group(ManagedValue<?> set, String name, Built<?> setup) implements Step {
        public Group {
            Objects.requireNonNull(set, "set");
            if (name == null || name.isBlank()) throw new IllegalArgumentException("a group needs a name");
            Objects.requireNonNull(setup, "setup");
        }
    }

    /**
     * The value the tab's slot of {@code type} holds, over the host's own sample. The host matches {@code type} to a
     * slot by its binary name, never by class identity.
     */
    public record Sample(Class<?> type, Built<?> sample) implements Step {
        public Sample {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(sample, "sample");
        }
    }

    /**
     * The files under {@code folder} of the plugin's jar, copied into the showcase's resources keeping their paths
     * below it: {@code showcase/images/camp.png} of {@code resources("showcase")} is the showcase's
     * {@code images/camp.png}.
     */
    public record Resources(String folder) implements Step {
        public Resources {
            String named = folder == null ? "" : folder.strip().replaceAll("^/+|/+$", "");
            if (named.isBlank()) throw new IllegalArgumentException("resources(…) needs a folder, not the jar's root");
            folder = named;
        }
    }

    private static final Showcase NONE = new Showcase(List.of());

    private final List<Step> steps;

    private Showcase(List<Step> steps) {
        this.steps = steps;
    }

    /** A showcase holding nothing beyond what binding writes. */
    public static Showcase of() {
        return NONE;
    }

    /** The showcase's own expression of the method value {@code value}, in place of the one binding writes. */
    public <T> Showcase value(ManagedMethod<T> value, Built<? extends T> expr) {
        return with(new Value(value, expr));
    }

    /**
     * A constant {@code member} of the open set {@code set}, its value {@code value}: in a set of classes, a field of
     * one of its classes, {@code Member.of("HOME", "camp")}, whose type is the field's, not the set's. The host
     * refuses a value of the wrong type when it writes it.
     */
    public Showcase constant(ManagedValue<?> set, Member member, Built<?> value) {
        return with(new Constant(set, member, value));
    }

    /** A class of the set of classes {@code set}, its constant {@code name}, built by {@code setup}. */
    public Showcase group(ManagedValue<?> set, String name, Built<?> setup) {
        return with(new Group(set, name, setup));
    }

    /** The value the <i>Looks like</i> tab's slot of {@code type} holds. */
    public <T> Showcase sample(Class<T> type, Built<? extends T> sample) {
        return with(new Sample(type, sample));
    }

    /** The files under {@code folder} of the plugin's jar, copied into the showcase's resources. */
    public Showcase resources(String folder) {
        return with(new Resources(folder));
    }

    /** What the steps named, in their order. */
    public List<Step> steps() {
        return steps;
    }

    /** Whether no step was given. */
    public boolean isEmpty() {
        return steps.isEmpty();
    }

    /** This showcase's steps, then {@code next}'s: what several holders give, in the order they were named. */
    Showcase then(Showcase next) {
        if (next == null || next.isEmpty()) return this;
        if (isEmpty()) return next;
        List<Step> all = new ArrayList<>(steps);
        all.addAll(next.steps);
        return new Showcase(List.copyOf(all));
    }

    private Showcase with(Step step) {
        List<Step> all = new ArrayList<>(steps);
        all.add(step);
        return new Showcase(List.copyOf(all));
    }
}
