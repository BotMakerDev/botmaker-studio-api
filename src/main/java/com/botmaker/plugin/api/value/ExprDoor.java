// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.value;

import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

/**
 * Finds the {@link Expr.Host}: the contract's own loader first, then the thread's context loader. A host found is
 * kept; none found is looked for again at the next use, so an early call on a thread without the host's loader does
 * not lose it for good.
 */
final class ExprDoor {

    private static volatile Expr.Host found;

    private ExprDoor() {
    }

    static Expr.Host host() {
        Expr.Host host = found;
        if (host != null) return host;
        host = find(Expr.class.getClassLoader()).or(() -> find(Thread.currentThread().getContextClassLoader()))
                .orElseThrow(() -> new IllegalStateException("No BotMaker host builds expressions here: Expr.of and"
                        + " Expr.call run inside Studio, the core or a run; a plugin's test gets one from plugin-host's"
                        + " Exprs"));
        found = host;
        return host;
    }

    private static Optional<Expr.Host> find(ClassLoader loader) {
        if (loader == null) return Optional.empty();
        try {
            return ServiceLoader.load(Expr.Host.class, loader).findFirst();
        } catch (ServiceConfigurationError broken) {
            throw new IllegalStateException("The BotMaker host's Expr.Host cannot be loaded: " + broken.getMessage(),
                    broken);
        }
    }
}
