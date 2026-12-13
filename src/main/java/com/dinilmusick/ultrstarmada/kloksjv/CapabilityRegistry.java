package com.dinilmusick.ultrstarmada.kloksjv;

import com.dinilmusick.ultrstarmada.gutjv.GutUtils;
import com.dinilmusick.ultrstarmada.krnljv.KernelRegistry;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class CapabilityRegistry {
    public static final String VERSION = "0.1.0";

    private final KernelRegistry kernel;
    private final Set<String> capabilities = ConcurrentHashMap.newKeySet();

    public CapabilityRegistry() {
        this(new KernelRegistry());
    }

    public CapabilityRegistry(KernelRegistry kernel) {
        GutUtils.invariant(kernel != null, "KernelRegistry is required");
        this.kernel = kernel;
    }

    public KernelRegistry getKernel() {
        return kernel;
    }

    public String register(String slug, Function<Map<String, Object>, Object> handler) {
        String normalized = GutUtils.normalizeSlug(slug);
        GutUtils.invariant(!normalized.isEmpty(), "Capability slug is required");
        capabilities.add(normalized);
        kernel.register(normalized, handler);
        return normalized;
    }

    public Object invoke(String slug, Map<String, Object> payload) {
        String normalized = GutUtils.normalizeSlug(slug);
        if (!capabilities.contains(normalized)) {
            throw new IllegalArgumentException("Unknown capability: " + slug);
        }
        return kernel.dispatch(normalized, payload);
    }

    public Set<String> list() {
        return Collections.unmodifiableSet(capabilities);
    }
}
