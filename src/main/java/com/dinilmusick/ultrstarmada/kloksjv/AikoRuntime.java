package com.dinilmusick.ultrstarmada.kloksjv;

import com.dinilmusick.ultrstarmada.frnljv.FrnlRuntime;
import com.dinilmusick.ultrstarmada.gutjv.GutStrings;
import com.dinilmusick.ultrstarmada.krnljv.ServiceRuntime;
import java.util.*;
import java.util.function.Function;

public class AikoRuntime {
    public record KloksContract(String id, String kind, String version) {
        public boolean isValid() { return !GutStrings.isBlank(id) && !GutStrings.isBlank(kind); }
    }

    public record MidiEvent(int channel, int note, int velocity, String kind) {}

    private final ServiceRuntime kernel = new ServiceRuntime();
    private final FrnlRuntime frontend = new FrnlRuntime();
    private final Map<String, Function<Object, Object>> functions = new TreeMap<>();
    private final Map<String, Function<Map<String, Object>, Map<String, Object>>> nodes = new LinkedHashMap<>();
    private final Map<String, List<String>> edges = new LinkedHashMap<>();
    private final Map<String, Function<Map<String, Object>, Map<String, Object>>> routes = new LinkedHashMap<>();
    private final Map<String, Map<String, Function<Object[], Object>>> wasmModules = new LinkedHashMap<>();
    private final List<MidiEvent> midiEvents = new ArrayList<>();

    public ServiceRuntime kernel() { return kernel; }
    public FrnlRuntime frontend() { return frontend; }

    public void registerFunction(String name, Function<Object, Object> fn) { functions.put(name, fn); }
    public Object invokeFunction(String name, Object arg) {
        if (!functions.containsKey(name)) throw new IllegalArgumentException("Unknown function: " + name);
        return functions.get(name).apply(arg);
    }

    public List<Object> executePipeline(List<String> steps, Object payload) {
        List<Object> out = new ArrayList<>();
        Object cur = payload;
        for (String step : steps) {
            cur = invokeFunction(step, cur);
            out.add(cur);
        }
        return out;
    }

    public void addNode(String id, Function<Map<String, Object>, Map<String, Object>> fn) {
        nodes.put(id, fn);
        edges.putIfAbsent(id, new ArrayList<>());
    }

    public void addEdge(String src, String dst) {
        edges.computeIfAbsent(src, k -> new ArrayList<>()).add(dst);
    }

    public Map<String, Object> runGraph(String start, Map<String, Object> state) {
        Map<String, Object> ctx = new LinkedHashMap<>(state);
        List<String> visited = new ArrayList<>();
        String cur = start;
        while (cur != null && !visited.contains(cur)) {
            visited.add(cur);
            if (nodes.containsKey(cur)) ctx.putAll(nodes.get(cur).apply(ctx));
            List<String> nxt = edges.getOrDefault(cur, List.of());
            cur = nxt.isEmpty() ? null : nxt.get(0);
        }
        ctx.put("_visited", visited);
        return ctx;
    }

    public void route(String endpoint, Function<Map<String, Object>, Map<String, Object>> handler) { routes.put(endpoint, handler); }
    public Map<String, Object> request(String endpoint, Map<String, Object> req) {
        if (!routes.containsKey(endpoint)) return Map.of("ok", false, "error", "not_found");
        return Map.of("ok", true, "data", routes.get(endpoint).apply(req));
    }

    public Map<String, Object> resolveIntent(String utterance) {
        String[] parts = utterance == null ? new String[0] : utterance.trim().toLowerCase().split("\\s+");
        String intent = parts.length > 0 && !parts[0].isEmpty() ? parts[0] : "none";
        return Map.of("intent", intent, "tokens", Arrays.asList(parts));
    }

    public void loadWasm(String mod, Map<String, Function<Object[], Object>> exports) { wasmModules.put(mod, exports); }
    public Object callWasm(String mod, String export, Object... args) { return wasmModules.get(mod).get(export).apply(args); }

    public void emitMidi(MidiEvent ev) { midiEvents.add(ev); }
    public List<MidiEvent> midiEvents() { return List.copyOf(midiEvents); }
}
