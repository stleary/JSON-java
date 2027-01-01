package org.json.junit;

/*
Public Domain.
*/

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.Writer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.XML;
import org.json.XMLParserConfiguration;
import org.junit.Test;

/**
 * Serialization depth tests for issue #1056 / PR #1107.
 * <p>
 * Anything the library can parse must still serialize, and a cyclic
 * structure must fail with a single, readable JSONException.
 */
public class SerializationDepthTest {

    /**
     * Deeper than ParserConfiguration.DEFAULT_MAXIMUM_NESTING_DEPTH (512).
     * JSONTokener does not limit nesting depth when parsing JSON text,
     * so structures this deep are reachable through ordinary parsing.
     */
    private static final int DEEP = 1000;

    /** Largest acceptable length of a JSONException cause chain for a cycle. */
    private static final int MAX_CAUSE_CHAIN = 5;

    private static String deepObjectText(int depth) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < depth; ++i) {
            sb.append("{\"a\":");
        }
        sb.append('1');
        for (int i = 0; i < depth; ++i) {
            sb.append('}');
        }
        return sb.toString();
    }

    private static String deepArrayText(int depth) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < depth; ++i) {
            sb.append('[');
        }
        sb.append('1');
        for (int i = 0; i < depth; ++i) {
            sb.append(']');
        }
        return sb.toString();
    }

    private static int causeChainLength(Throwable t) {
        int length = 0;
        for (Throwable c = t; c != null; c = c.getCause()) {
            ++length;
        }
        return length;
    }

    /**
     * Regression: a deep JSONObject that parsed successfully must
     * serialize back to the same text with toString().
     */
    @Test
    public void deepParsedObjectShouldRoundTrip() {
        String text = deepObjectText(DEEP);
        String out = new JSONObject(text).toString();
        assertNotNull("toString() returned null", out);
        assertTrue("Round-trip text differs", text.equals(out));
    }

    /**
     * Regression: indented output of a deep parsed JSONObject must not throw.
     */
    @Test
    public void deepParsedObjectShouldSerializeWithIndent() {
        JSONObject jo = new JSONObject(deepObjectText(DEEP));
        assertNotNull(jo.toString(2));
    }

    /**
     * Regression: a deep JSONArray that parsed successfully must
     * serialize back to the same text.
     */
    @Test
    public void deepParsedArrayShouldRoundTrip() {
        String text = deepArrayText(DEEP);
        String out = new JSONArray(text).toString();
        assertNotNull("toString() returned null", out);
        assertTrue("Round-trip text differs", text.equals(out));
    }

    /**
     * Regression: XML parsed with a raised maxNestingDepth must still
     * serialize as JSON.
     */
    @Test
    public void deepXmlWithRaisedLimitShouldSerialize() {
        StringBuilder xml = new StringBuilder();
        for (int i = 0; i < DEEP; ++i) {
            xml.append("<a>");
        }
        xml.append('v');
        for (int i = 0; i < DEEP; ++i) {
            xml.append("</a>");
        }
        JSONObject jo = XML.toJSONObject(xml.toString(),
                XMLParserConfiguration.ORIGINAL.withMaxNestingDepth(DEEP + 1));
        assertNotNull(jo.toString());
    }

    /**
     * A directly cyclic JSONObject must fail with a JSONException whose
     * cause chain is short, not one wrapper per nesting level.
     */
    @Test
    public void selfReferentialObjectShouldFailWithShortCauseChain() {
        JSONObject jo = new JSONObject();
        jo.put("self", jo);
        try {
            jo.toString(2);
            fail("Expected JSONException for cyclic JSONObject");
        } catch (JSONException e) {
            int length = causeChainLength(e);
            assertTrue("Cause chain too long: " + length, length <= MAX_CAUSE_CHAIN);
        }
    }

    /**
     * An indirect cycle (object -> array -> object) must fail with a
     * short cause chain.
     */
    @Test
    public void indirectCycleShouldFailWithShortCauseChain() {
        JSONObject jo = new JSONObject();
        JSONArray ja = new JSONArray();
        jo.put("arr", ja);
        ja.put(jo);
        try {
            ja.toString(2);
            fail("Expected JSONException for cyclic structure");
        } catch (JSONException e) {
            int length = causeChainLength(e);
            assertTrue("Cause chain too long: " + length, length <= MAX_CAUSE_CHAIN);
        }
    }

    /**
     * The no-arg toString() contract is unchanged for cycles: null,
     * not a StackOverflowError.
     */
    @Test
    public void cyclicArrayToStringShouldReturnNull() {
        JSONArray ja = new JSONArray();
        ja.put(ja);
        assertNull(ja.toString());
    }

    /**
     * The same JSONObject referenced from two keys is shared, not cyclic,
     * and must serialize at both positions.
     */
    @Test
    public void sharedObjectUnderTwoKeysShouldSerialize() {
        JSONObject child = new JSONObject().put("x", 1);
        JSONObject parent = new JSONObject();
        parent.put("a", child);
        parent.put("b", child);
        JSONObject expected = new JSONObject("{\"a\":{\"x\":1},\"b\":{\"x\":1}}");
        assertTrue(expected.similar(new JSONObject(parent.toString())));
    }

    /**
     * The same JSONArray repeated as sibling elements is shared, not cyclic,
     * and must serialize at every position.
     */
    @Test
    public void sharedArrayRepeatedInArrayShouldSerialize() {
        JSONArray child = new JSONArray().put(1).put(2);
        JSONArray parent = new JSONArray().put(child).put(child).put(child);
        assertTrue("[[1,2],[1,2],[1,2]]".equals(parent.toString()));
    }

    /**
     * A shared container reached by two paths at different depths
     * (a diamond) is not a cycle and must serialize.
     */
    @Test
    public void sharedContainerAtDifferentDepthsShouldSerialize() {
        JSONObject shared = new JSONObject().put("v", true);
        JSONObject inner = new JSONObject().put("s", shared);
        JSONObject root = new JSONObject();
        root.put("direct", shared);
        root.put("nested", new JSONArray().put(inner).put(shared));
        JSONObject expected = new JSONObject(
                "{\"direct\":{\"v\":true},\"nested\":[{\"s\":{\"v\":true}},{\"v\":true}]}");
        assertTrue(expected.similar(new JSONObject(root.toString(2))));
    }
    /**
     * A subclass that overrides the public write method must still be
     * honored when it is nested inside another container, as on master.
     */
    @Test
    public void nestedSubclassWriteOverrideShouldBeHonored() {
        JSONObject redacting = new JSONObject() {
            @Override
            public Writer write(Writer writer, int indentFactor, int indent) {
                try {
                    writer.write("\"<redacted>\"");
                } catch (IOException e) {
                    throw new JSONException(e);
                }
                return writer;
            }
        };
        redacting.put("secret", "x");
        JSONArray tagged = new JSONArray() {
            @Override
            public Writer write(Writer writer, int indentFactor, int indent) {
                try {
                    writer.write("\"<array>\"");
                } catch (IOException e) {
                    throw new JSONException(e);
                }
                return writer;
            }
        };
        tagged.put(1);
        JSONObject parent = new JSONObject();
        parent.put("token", redacting);
        parent.put("list", new JSONArray().put(tagged));
        JSONObject expected = new JSONObject(
                "{\"token\":\"<redacted>\",\"list\":[\"<array>\"]}");
        assertTrue(expected.similar(new JSONObject(parent.toString())));
    }

    /**
     * An independent serialization started from user code while a write
     * is in progress (here, from a Writer) is not a cycle, and must not be
     * affected by the outer write.
     */
    @Test
    public void independentWriteDuringWriteShouldSerialize() {
        final JSONObject jo = new JSONObject().put("a", 1);
        final StringBuilder captured = new StringBuilder();
        jo.write(new Writer() {
            @Override
            public void write(char[] cbuf, int off, int len) {
                if (captured.length() == 0) {
                    captured.append(jo.toString());
                }
            }
            @Override
            public void flush() {
            }
            @Override
            public void close() {
            }
        });
        assertTrue("{\"a\":1}".equals(captured.toString()));
    }

}
