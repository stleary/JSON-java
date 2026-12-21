package org.json.junit.data;

import java.util.Collections;
import java.util.List;

/**
 * Test bean whose properties hold beans with a null-valued property, directly,
 * in an array and in a list. Used to check that a JSONParserConfiguration
 * reaches nested beans.
 */
public class NestedNullBean {

    /**
     * Bean with a single null-valued property.
     */
    public static class Inner {
        public String getValue() {
            return null;
        }
    }

    public Inner getInner() {
        return new Inner();
    }

    public Inner[] getArray() {
        return new Inner[] { new Inner() };
    }

    public List<Inner> getList() {
        return Collections.singletonList(new Inner());
    }
}
