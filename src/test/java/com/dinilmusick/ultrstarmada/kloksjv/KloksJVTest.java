package com.dinilmusick.ultrstarmada.kloksjv;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

public class KloksJVTest {
    @Test
    void testKloksParity() {
        assertTrue(new AikoRuntime.KloksContract("c1", "workflow", "0.1.0").isValid());
        AikoRuntime aiko = new AikoRuntime();
        aiko.registerFunction("double", x -> ((Integer) x) * 2);
        aiko.registerFunction("inc", x -> ((Integer) x) + 1);
        assertEquals(List.of(6, 7), aiko.executePipeline(List.of("double", "inc"), 3));

        aiko.addNode("start", s -> Map.of("step", ((Integer) s.getOrDefault("step", 0)) + 1));
        aiko.addNode("end", s -> Map.of("done", true));
        aiko.addEdge("start", "end");
        Map<String, Object> res = aiko.runGraph("start", Map.of("step", 1));
        assertEquals(true, res.get("done"));
        assertEquals(List.of("start", "end"), res.get("_visited"));

        aiko.route("/ping", req -> Map.of("pong", req.get("v")));
        var resp = aiko.request("/ping", Map.of("v", 42));
        assertEquals(true, resp.get("ok"));
        assertEquals("play", aiko.resolveIntent("Play Track").get("intent"));

        aiko.loadWasm("math", Map.of("add", args -> ((Integer) args[0]) + ((Integer) args[1])));
        assertEquals(5, aiko.callWasm("math", "add", 2, 3));

        aiko.emitMidi(new AikoRuntime.MidiEvent(1, 60, 100, "note_on"));
        assertEquals(1, aiko.midiEvents().size());
    }
}
