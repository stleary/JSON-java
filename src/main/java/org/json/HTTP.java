package org.json;

/*
Public Domain.
*/

import java.util.Locale;

/**
 * Convert an HTTP header to a JSONObject and back.
 * @author JSON.org
 * @version 2015-12-09
 */
public class HTTP {

    /**
     * Constructs a new HTTP object.
     */
    public HTTP() {
    }

    /** Carriage return/line feed. */
    public static final String CRLF = "\r\n";

    /**
     * Convert an HTTP header string into a JSONObject. It can be a request
     * header or a response header. A request header will contain
     * <pre>{
     *    Method: "POST" (for example),
     *    "Request-URI": "/" (for example),
     *    "HTTP-Version": "HTTP/1.1" (for example)
     * }</pre>
     * A response header will contain
     * <pre>{
     *    "HTTP-Version": "HTTP/1.1" (for example),
     *    "Status-Code": "200" (for example),
     *    "Reason-Phrase": "OK" (for example)
     * }</pre>
     * In addition, the other parameters in the header will be captured, using
     * the HTTP field names as JSON names, so that <pre>{@code
     *    Date: Sun, 26 May 2002 18:06:04 GMT
     *    Cookie: Q=q2=PPEAsg--; B=677gi6ouf29bn&b=2&f=s
     *    Cache-Control: no-cache}</pre>
     * become
     * <pre>{@code
     *    Date: "Sun, 26 May 2002 18:06:04 GMT",
     *    Cookie: "Q=q2=PPEAsg--; B=677gi6ouf29bn&b=2&f=s",
     *    "Cache-Control": "no-cache",
     * ...}</pre>
     * It does no further checking or conversion. It does not parse dates.
     * It does not do '%' transforms on URLs.
     * @param string An HTTP header string.
     * @return A JSONObject containing the elements and attributes
     * of the XML string.
     * @throws JSONException if a called function fails
     */
    public static JSONObject toJSONObject(String string) throws JSONException {
        JSONObject     jo = new JSONObject();
        HTTPTokener    x = new HTTPTokener(string);
        String         token;

        token = x.nextToken();
        if (token.toUpperCase(Locale.ROOT).startsWith("HTTP")) {

// Response

            jo.put("HTTP-Version", token);
            jo.put("Status-Code", x.nextToken());
            jo.put("Reason-Phrase", x.nextTo('\0'));
            x.next();

        } else {

// Request

            jo.put("Method", token);
            jo.put("Request-URI", x.nextToken());
            jo.put("HTTP-Version", x.nextToken());
        }

// Fields

        while (x.more()) {
            String name = x.nextTo(':');
            x.next(':');
            jo.put(name, x.nextTo('\0'));
            x.next();
        }
        return jo;
    }


    /**
     * Convert a JSONObject into an HTTP header. A request header must contain
     * <pre>{
     *    Method: "POST" (for example),
     *    "Request-URI": "/" (for example),
     *    "HTTP-Version": "HTTP/1.1" (for example)
     * }</pre>
     * A response header must contain
     * <pre>{
     *    "HTTP-Version": "HTTP/1.1" (for example),
     *    "Status-Code": "200" (for example),
     *    "Reason-Phrase": "OK" (for example)
     * }</pre>
     * Any other members of the JSONObject will be output as HTTP fields.
     * The result will end with two CRLF pairs.
     * @param jo A JSONObject
     * @return An HTTP header string.
     * @throws JSONException if the object does not contain enough
     *  information, or if a name or value that would be output contains
     *  a carriage return or a line feed.
     */
    public static String toString(JSONObject jo) throws JSONException {
        StringBuilder       sb = new StringBuilder();
        if (jo.has("Status-Code") && jo.has("Reason-Phrase")) {
            sb.append(noLineEnd("HTTP-Version", jo.getString("HTTP-Version")));
            sb.append(' ');
            sb.append(noLineEnd("Status-Code", jo.getString("Status-Code")));
            sb.append(' ');
            sb.append(noLineEnd("Reason-Phrase", jo.getString("Reason-Phrase")));
        } else if (jo.has("Method") && jo.has("Request-URI")) {
            sb.append(noLineEnd("Method", jo.getString("Method")));
            sb.append(' ');
            sb.append('"');
            sb.append(noLineEnd("Request-URI", jo.getString("Request-URI")));
            sb.append('"');
            sb.append(' ');
            sb.append(noLineEnd("HTTP-Version", jo.getString("HTTP-Version")));
        } else {
            throw new JSONException("Not enough material for an HTTP header.");
        }
        sb.append(CRLF);
        // Don't use the new entrySet API to maintain Android support
        for (final String key : jo.keySet()) {
            String value = jo.optString(key);
            if (!"HTTP-Version".equals(key)      && !"Status-Code".equals(key) &&
                    !"Reason-Phrase".equals(key) && !"Method".equals(key) &&
                    !"Request-URI".equals(key)   && !JSONObject.NULL.equals(value)) {
                sb.append(noLineEnd(key, key));
                sb.append(": ");
                sb.append(noLineEnd(key, value));
                sb.append(CRLF);
            }
        }
        sb.append(CRLF);
        return sb.toString();
    }

    /**
     * Check that a name or value has no carriage return and no line feed
     * before it is written to an HTTP header. Either character would end
     * the line, so the rest of the string would be read as more fields or
     * as the end of the header.
     * @param key The key of the JSONObject member the string comes from.
     * @param string The name or value to be written.
     * @return The string, unchanged.
     * @throws JSONException if the string contains a CR or LF.
     */
    private static String noLineEnd(String key, String string) throws JSONException {
        if (string.indexOf('\r') >= 0 || string.indexOf('\n') >= 0) {
            throw new JSONException("JSONObject[" + JSONObject.quote(key)
                    + "] has a CR or LF in its name or value,"
                    + " which is not allowed in an HTTP header.");
        }
        return string;
    }
}
