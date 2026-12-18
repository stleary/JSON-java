package org.json;

/*
Public Domain.
*/

/**
 * Thrown when a cyclic reference is detected while serializing a
 * {@link JSONObject} or a {@link JSONArray}.
 * <p>
 * This exception is package-private on purpose: it is an internal detail of
 * the serialization code, not part of the public API. It extends
 * {@link JSONException} so existing callers that handle JSONException keep
 * working, and the value-writing helpers rethrow it as-is instead of wrapping
 * it again at every nesting level, so the reported exception stays readable
 * and its cause chain short.
 */
final class JSONCyclicException extends JSONException {

    /** Serialization ID */
    private static final long serialVersionUID = 0;

    /**
     * Constructs a JSONCyclicException with an explanatory message.
     *
     * @param message
     *            Detail about the reason for the exception.
     */
    JSONCyclicException(final String message) {
        super(message);
    }
}
