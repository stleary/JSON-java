package org.json.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONPointerException;
import org.junit.Test;

/**
 * Pins JSON-java's existing pointer behavior, including extensions to RFC 6901.
 */
public class JSONPointerConformanceTest {

    @Test
    public void arrayIndexSpellingDoesNotAffectObjectKeys() {
        JSONObject document = new JSONObject()
                .put("items", new JSONArray().put("zero").put("one"))
                .put("01", "leading zero").put("+1", "plus").put("-0", "minus");

        assertEquals("one", document.query("/items/01"));
        assertEquals("one", document.query("/items/+1"));
        assertEquals("zero", document.query("/items/-0"));
        assertEquals("leading zero", document.query("/01"));
        assertEquals("plus", document.query("/+1"));
        assertEquals("minus", document.query("/-0"));
    }

    @Test
    public void invalidArrayIndicesFailQueryButReturnNullForOptQuery() {
        JSONArray array = new JSONArray().put("zero");
        for (String pointer : new String[] {"/-", "/-1", "/2147483648"}) {
            try {
                array.query(pointer);
                fail("Expected JSONPointerException for " + pointer);
            } catch (JSONPointerException expected) {
                assertNull(pointer, array.optQuery(pointer));
            }
        }
    }

    @Test
    public void missingMemberDiffersFromExplicitJsonNull() {
        JSONObject document = new JSONObject().put("present", JSONObject.NULL);
        assertSame(JSONObject.NULL, document.query("/present"));
        assertSame(JSONObject.NULL, document.optQuery("/present"));
        assertNull(document.query("/missing"));
        assertNull(document.optQuery("/missing"));
    }

    @Test(expected = JSONPointerException.class)
    public void missingIntermediateMemberPreventsFurtherTraversal() {
        new JSONObject().query("/missing/child");
    }

    @Test
    public void fragmentDecodingPrecedesTokenSplitting() {
        JSONObject document = new JSONObject()
                .put("a", new JSONObject().put("b", "nested"))
                .put("a/b", "slash")
                .put("a%2Fb", "percent");

        assertEquals("nested", document.query("#/a%2Fb"));
        assertEquals("slash", document.query("#/a~1b"));
        assertEquals("percent", document.query("#/a%252Fb"));
        assertEquals("percent", document.query("/a%2Fb"));
    }

    @Test
    public void malformedFragmentsAreRejectedByQueryAndOptQuery() {
        JSONObject document = new JSONObject().put("foo", "value");
        for (String pointer : new String[] {"#foo", "#%2Ffoo", "#/%zz"}) {
            try {
                document.query(pointer);
                fail("Expected IllegalArgumentException from query for " + pointer);
            } catch (IllegalArgumentException expected) {
                // the pointer is rejected
            }
            try {
                document.optQuery(pointer);
                fail("Expected IllegalArgumentException from optQuery for " + pointer);
            } catch (IllegalArgumentException expected) {
                // optQuery does not suppress rejected pointers
            }
        }
    }

    @Test
    public void emptyAndPaddedTokensAreNotArrayIndices() {
        JSONArray array = new JSONArray().put("zero").put("one");
        for (String pointer : new String[] {"/", "/ 1"}) {
            try {
                array.query(pointer);
                fail("Expected JSONPointerException for \"" + pointer + "\"");
            } catch (JSONPointerException expected) {
                assertNull(pointer, array.optQuery(pointer));
            }
        }
    }

    @Test
    public void unrecognizedTildeSequencesAreLiteral() {
        JSONObject document = new JSONObject().put("~", "tilde").put("~2", "tilde two");
        assertEquals("tilde", document.query("/~"));
        assertEquals("tilde two", document.query("/~2"));
    }
}
