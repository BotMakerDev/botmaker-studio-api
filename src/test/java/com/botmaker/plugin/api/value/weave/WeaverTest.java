// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value.weave;

import com.botmaker.bot.chains.Call;
import com.botmaker.bot.chains.Chains;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaverTest {

    private static final String PACKAGE = "com/botmaker/plugin/api/value/weave/fixture/";

    private static Map<String, byte[]> original;
    private static Map<String, byte[]> woven;
    private static ClassLoader loader;

    @BeforeAll
    static void weaveFixtures() throws IOException, URISyntaxException {
        Path dir = Path.of(WeaverTest.class.getResource("fixture").toURI());
        original = new HashMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                String name = file.getFileName().toString();
                original.put(PACKAGE + name.substring(0, name.length() - ".class".length()), Files.readAllBytes(file));
            }
        }
        woven = Weaver.weave(original);
        Map<String, byte[]> all = new HashMap<>(original);
        all.putAll(woven);
        loader = new FixtureLoader(all);
    }

    @Test
    void recordsFactoryAndLinks() throws Exception {
        Object tap = call(type("Tap"), "on", "a");
        tap = call(tap, "serves", (Object) new String[] {"g"});
        tap = call(tap, "free");
        assertEquals(List.of("on", "serves", "free"), names(tap));
        Method moved = type("Tap").getDeclaredMethod("on$link", String.class);
        assertTrue(Modifier.isPrivate(moved.getModifiers()) && moved.isSynthetic());
        assertTrue(Arrays.stream(type("Tap").getDeclaredMethods()).noneMatch(m -> m.getName().equals("target$link")));
        assertTrue(type("Tap").getMethod("serves", String[].class).isVarArgs());
    }

    @Test
    void constructorOutsideItsClassStartsAChain() throws Exception {
        Object volume = call(type("Helpers"), "built", 2);
        assertEquals(type("Volume").getConstructor(int.class), invoked(volume, 0).method());
        assertEquals(List.of(2), invoked(volume, 0).args());
        assertEquals("louder", invoked(volume, 1).method().getName());
        assertEquals(3, call(Chains.replay(Chains.of(volume).orElseThrow()).orElseThrow(), "level"));
        // Inside its own class a constructor records nothing: the factory's call is the chain.
        assertEquals(List.of("on"), names(call(type("Tap"), "on", "b")));
    }

    @Test
    void recordCanonicalConstructorStartsNoChain() throws Exception {
        assertTrue(Chains.of(call(type("Helpers"), "copied", "a")).isEmpty());
    }

    @Test
    void subclassWithInheritedLinksStartsAChain() throws Exception {
        Object loud = call(type("Helpers"), "loud", 3);
        assertEquals(type("Volume$Loud").getConstructor(int.class), invoked(loud, 0).method());
        assertEquals(List.of(3), invoked(loud, 0).args());
    }

    @Test
    void interfaceStaticFactoryRecords() throws Exception {
        Object idle = call(type("Step"), "idle");
        assertEquals(List.of("idle"), names(idle));
        assertEquals(List.of("idle", "twice"), names(call(idle, "twice")));
    }

    @Test
    void helperClassFactoryRecords() throws Exception {
        Object tap = call(type("Helpers"), "tapAt", "ok");
        assertEquals(List.of("tapAt"), names(tap));
        assertEquals(type("Helpers"), invoked(tap, 0).method().getDeclaringClass());
        assertEquals(List.of("on"), names(call(type("Helpers"), "seed")));
        assertFalse(Chains.woven(type("Helpers")));
    }

    @Test
    void nestedTypeWoven() throws Exception {
        Object inner = call(call(type("Outer$Inner"), "of", 1), "plus", 2);
        assertEquals(List.of("of", "plus"), names(inner));
        assertEquals(List.of(2), invoked(inner, 1).args());
    }

    @Test
    void abstractAndBridgeUntouched() throws Exception {
        assertTrue(Arrays.stream(type("Step").getDeclaredMethods()).noneMatch(m -> m.getName().equals("then$link")));
        List<Method> thens = Arrays.stream(type("Tap").getDeclaredMethods())
                .filter(m -> m.getName().startsWith("then")).toList();
        assertEquals(1, thens.stream().filter(m -> m.getName().equals("then$link")).count());
        assertTrue(thens.stream().anyMatch(m -> m.getName().equals("then") && m.isBridge()));
        Object tap = call(call(type("Tap"), "on", "a"), "then", call(type("Step"), "idle"));
        assertEquals(List.of("on", "then"), names(tap));
    }

    @Test
    void valueKeepsItsCallsInItsField() throws Exception {
        Object tap = call(call(type("Tap"), "on", "a"), "free");
        Chains.Recorded recorded = assertInstanceOf(Chains.Recorded.class, tap);
        assertEquals(Chains.of(tap).orElseThrow(), recorded.$calls());
        assertInstanceOf(Chains.Recorded.class, call(type("Step"), "idle"));
        assertTrue(Chains.Recorded.class.isAssignableFrom(type("Based")));
        assertEquals(List.of(Chains.Recorded.class), Arrays.asList(type("Base").getInterfaces()));
        assertEquals(List.of(), Arrays.asList(type("Based").getInterfaces()));
        assertFalse(Chains.Recorded.class.isAssignableFrom(type("Helpers")));
        // javac skips a synthetic method when it checks an implementation: a bot's subclass would not compile.
        for (Method method : type("Base").getDeclaredMethods()) {
            if (method.getName().equals("$calls")) assertFalse(method.isSynthetic(), method.toString());
        }
    }

    @Test
    void rerunIsNoOp() {
        Map<String, byte[]> all = new HashMap<>(original);
        all.putAll(woven);
        assertEquals(Map.of(), Weaver.weave(all));
    }

    @Test
    void sealedInterfaceNamed() {
        Class<?> mark = type("Mark");
        Object named = Chains.named(mark, "Marks.A");
        assertTrue(mark.isInstance(named));
        assertEquals(List.of("$named"), names(named));
        assertEquals(mark, invoked(named, 0).method().getDeclaringClass());
        assertEquals(List.of("Marks.A"), invoked(named, 0).args());
        assertEquals(1, mark.getPermittedSubclasses().length);
        assertEquals(named, Chains.named(mark, "Marks.A"));
    }

    @Test
    void interfaceNamed() {
        Class<?> hint = type("Hint");
        Object named = Chains.named(hint, "Hints.X");
        assertTrue(hint.isInstance(named));
        assertTrue(named.getClass().isRecord());
        assertEquals(named, Chains.named(hint, "Hints.X"));
        assertNotEquals(named, Chains.named(hint, "Hints.Y"));
    }

    @Test
    void recordNamed() throws Exception {
        Class<?> tap = type("Tap");
        Object a = Chains.named(tap, "Taps.A");
        assertTrue(tap.isRecord());
        assertEquals(List.of("target", "serves", "isFree", "next"),
                Arrays.stream(tap.getRecordComponents()).map(RecordComponent::getName).toList());
        assertEquals(a, Chains.named(tap, "Taps.A"));
        assertEquals(a.hashCode(), Chains.named(tap, "Taps.A").hashCode());
        assertNotEquals(a, Chains.named(tap, "Taps.B"));
        Object real = call(tap, "on", "x");
        assertNotEquals(a, real);
        assertNotEquals(real, a);
        assertEquals(real, call(tap, "on", "x"));
        assertNotEquals(real, call(tap, "on", "y"));
    }

    @Test
    void finalClassNamed() throws Exception {
        Class<?> words = type("Words");
        Object named = Chains.named(words, "Texts.HELLO");
        assertInstanceOf(words, named);
        assertEquals(named, Chains.named(words, "Texts.HELLO"));
        assertNotEquals(named, call(words, "of", "hello"));
        assertEquals(call(words, "of", "hi"), call(words, "of", "hi"));
        InvocationTargetException blank = assertThrows(InvocationTargetException.class, () -> call(words, "of", " "));
        assertInstanceOf(IllegalArgumentException.class, blank.getCause());
        assertTrue(Chains.woven(type("Plain")));
        assertEquals(Chains.named(type("Plain"), "P"), Chains.named(type("Plain"), "P"));
        Object plain = call(type("Plain"), "make");
        assertEquals(plain, plain);
        assertNotEquals(plain, call(type("Plain"), "make"));
    }

    @Test
    void noNoArgSuperHasNoNamed() throws Exception {
        assertFalse(Chains.woven(type("Based")));
        assertTrue(Chains.woven(type("Base")));
        assertEquals(List.of("make"), names(call(type("Based"), "make")));
    }

    @Test
    void finalEqualityAboveHasNoNamed() throws Exception {
        assertFalse(Chains.woven(type("FinalEqualitySub")));   // loading it would fail on a final method's override
        assertEquals(List.of("make"), names(call(type("FinalEqualitySub"), "make")));
    }

    private static Class<?> type(String simpleName) {
        try {
            return Class.forName(PACKAGE.replace('/', '.') + simpleName, true, loader);
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    private static Object call(Object target, String name, Object... args) throws Exception {
        Class<?> owner = target instanceof Class<?> type ? type : target.getClass();
        Method method = Arrays.stream(owner.getMethods())
                .filter(m -> m.getName().equals(name) && m.getParameterCount() == args.length && !m.isBridge())
                .findFirst().orElseThrow(() -> new AssertionError("no " + name));
        return method.invoke(target instanceof Class<?> ? null : target, args);
    }

    private static List<String> names(Object value) {
        return Chains.of(value).orElseThrow(() -> new AssertionError("no calls on " + value)).stream()
                .map(call -> ((Call.Invoked) call).method().getName()).toList();
    }

    private static Call.Invoked invoked(Object value, int index) {
        return (Call.Invoked) Chains.of(value).orElseThrow().get(index);
    }

    /** Defines the fixture classes, woven, ahead of the test's own loader. */
    private static final class FixtureLoader extends ClassLoader {

        private final Map<String, byte[]> classes;

        FixtureLoader(Map<String, byte[]> classes) {
            super(WeaverTest.class.getClassLoader());
            this.classes = classes;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                byte[] bytes = classes.get(name.replace('.', '/'));
                if (bytes == null) return super.loadClass(name, resolve);
                Class<?> found = findLoadedClass(name);
                if (found == null) found = defineClass(name, bytes, 0, bytes.length);
                if (resolve) resolveClass(found);
                return found;
            }
        }
    }
}
