package org.json.junit;

/*
Public Domain.
*/

import static org.junit.Assert.*;

import org.json.*;
import org.junit.Test;


/**
 * Unit tests for JSON-Java HTTP.java. See RFC7230.
 */
public class HTTPTest {

    /**
     * Attempt to call HTTP.toJSONObject() with a null string
     * Expects a NUllPointerException.
     */
    @Test(expected=NullPointerException.class)
    public void nullHTTPException() {
        String httpStr = null;
        HTTP.toJSONObject(httpStr);
    }

    /**
     * Attempt to call HTTP.toJSONObject() with a string containing
     * an empty object. Expects a JSONException.
     */
    @Test
    public void notEnoughHTTPException() {
        String httpStr = "{}";
        JSONObject jsonObject = new JSONObject(httpStr);
        try {
            HTTP.toString(jsonObject);
            assertTrue("Expected to throw exception", false);
        } catch (JSONException e) {
            assertTrue("Expecting an exception message",
                    "Not enough material for an HTTP header.".equals(e.getMessage()));
        }
    }

    /**
     * Call HTTP.toString() with a field value that contains a line end.
     * Written as it is, the rest of the value would be read as more fields,
     * or as the end of the header followed by a body. Expects a JSONException.
     */
    @Test
    public void lineEndInFieldValueException() {
        for (String lineEnd : new String[] {"\r\n", "\r", "\n"}) {
            JSONObject jsonObject = new JSONObject()
                    .put("HTTP-Version", "HTTP/1.1")
                    .put("Status-Code", "200")
                    .put("Reason-Phrase", "OK")
                    .put("X-Echo", "a" + lineEnd + "Set-Cookie: sid=1"
                            + lineEnd + lineEnd + "body");
            assertLineEndException(jsonObject, "X-Echo");
        }
    }

    /**
     * Call HTTP.toString() with a field name that contains a line end.
     * Expects a JSONException.
     */
    @Test
    public void lineEndInFieldNameException() {
        for (String lineEnd : new String[] {"\r\n", "\r", "\n"}) {
            String name = "X-Echo: a" + lineEnd + "Cookie";
            JSONObject jsonObject = new JSONObject()
                    .put("Method", "GET")
                    .put("Request-URI", "/")
                    .put("HTTP-Version", "HTTP/1.1")
                    .put(name, "sid=1");
            assertLineEndException(jsonObject, name);
        }
    }

    /**
     * Call HTTP.toString() with a line end in each part of the first line
     * of a response and of a request. Expects a JSONException.
     */
    @Test
    public void lineEndInFirstLineException() {
        for (String lineEnd : new String[] {"\r\n", "\r", "\n"}) {
            for (String key : new String[] {"HTTP-Version", "Status-Code", "Reason-Phrase"}) {
                JSONObject jsonObject = new JSONObject()
                        .put("HTTP-Version", "HTTP/1.1")
                        .put("Status-Code", "200")
                        .put("Reason-Phrase", "OK");
                jsonObject.put(key, jsonObject.getString(key) + lineEnd + "X-Added: 1");
                assertLineEndException(jsonObject, key);
            }
            for (String key : new String[] {"Method", "Request-URI", "HTTP-Version"}) {
                JSONObject jsonObject = new JSONObject()
                        .put("Method", "GET")
                        .put("Request-URI", "/")
                        .put("HTTP-Version", "HTTP/1.1");
                jsonObject.put(key, jsonObject.getString(key) + lineEnd + "X-Added: 1");
                assertLineEndException(jsonObject, key);
            }
        }
    }

    /**
     * Call HTTP.toString() with names and values that have no line end.
     * They are written as they are, and so is a tab in a value.
     */
    @Test
    public void noLineEndHTTPToString() {
        JSONObject response = new JSONObject()
                .put("HTTP-Version", "HTTP/1.1")
                .put("Status-Code", "200")
                .put("Reason-Phrase", "OK")
                .put("Content-Type", "text/xml;\tcharset=utf-8");
        assertEquals("HTTP/1.1 200 OK\r\n"
                + "Content-Type: text/xml;\tcharset=utf-8\r\n\r\n",
                HTTP.toString(response));
        JSONObject request = new JSONObject()
                .put("Method", "GET")
                .put("Request-URI", "/hello.txt")
                .put("HTTP-Version", "HTTP/1.1")
                .put("Host", "example.org");
        assertEquals("GET \"/hello.txt\" HTTP/1.1\r\n"
                + "Host: example.org\r\n\r\n",
                HTTP.toString(request));
    }

    /**
     * Expects HTTP.toString() to throw a JSONException that names the key
     * of the member with the line end. The key is quoted in the message,
     * so the message has no line end of its own.
     * @param jsonObject the object to convert
     * @param key the key of the member with the line end
     */
    private static void assertLineEndException(JSONObject jsonObject, String key) {
        try {
            HTTP.toString(jsonObject);
            fail("Expected to throw exception for " + key);
        } catch (JSONException e) {
            assertEquals("Expecting an exception message",
                    "JSONObject[" + JSONObject.quote(key)
                    + "] has a CR or LF in its name or value,"
                    + " which is not allowed in an HTTP header.",
                    e.getMessage());
        }
    }

    /**
     * Calling HTTP.toJSONObject() with an empty string will result in a 
     * populated JSONObject with keys but no values for Request-URI, Method,
     * and HTTP-Version.
     */
    @Test
    public void emptyStringHTTPRequest() {
        String httpStr = "";
        String expectedHTTPStr = "{\"Request-URI\":\"\",\"Method\":\"\",\"HTTP-Version\":\"\"}";
        JSONObject jsonObject = HTTP.toJSONObject(httpStr);
        JSONObject expectedJsonObject = new JSONObject(expectedHTTPStr);
        Util.compareActualVsExpectedJsonObjects(jsonObject,expectedJsonObject);
    }

    /**
     * Call HTTP.toJSONObject() with a Request-URI, Method,
     * and HTTP-Version.
     */
    @Test
    public void simpleHTTPRequest() {
        String httpStr = "GET /hello.txt HTTP/1.1";
        String expectedHTTPStr = 
            "{\"Request-URI\":\"/hello.txt\",\"Method\":\"GET\",\"HTTP-Version\":\"HTTP/1.1\"}";
        JSONObject jsonObject = HTTP.toJSONObject(httpStr);
        JSONObject expectedJsonObject = new JSONObject(expectedHTTPStr);
        Util.compareActualVsExpectedJsonObjects(jsonObject,expectedJsonObject);
    }

    /**
     * Call HTTP.toJSONObject() with a response string containing a
     * HTTP-Version, Status-Code, and Reason.
     */
    @Test
    public void simpleHTTPResponse() {
        String httpStr = "HTTP/1.1 200 OK";
        String expectedHTTPStr = 
            "{\"HTTP-Version\":\"HTTP/1.1\",\"Status-Code\":\"200\",\"Reason-Phrase\":\"OK\"}";
        JSONObject jsonObject = HTTP.toJSONObject(httpStr);
        JSONObject expectedJsonObject = new JSONObject(expectedHTTPStr);
        Util.compareActualVsExpectedJsonObjects(jsonObject,expectedJsonObject);
    }

    /**
     * Call HTTP.toJSONObject() with a full request string including
     * request headers. 
     */
    @Test
    public void extendedHTTPRequest() {
        String httpStr = 
            "POST /enlighten/calais.asmx HTTP/1.1\n"+
            "Host: api.opencalais.com\n"+
            "Content-Type: text/xml; charset=utf-8\n"+
            "Content-Length: 100\n"+
            "SOAPAction: \"http://clearforest.com/Enlighten\"";
        String expectedHTTPStr = 
            "{"+
            "\"Request-URI\":\"/enlighten/calais.asmx\","+
            "\"Host\":\"api.opencalais.com\","+
            "\"Method\":\"POST\","+
            "\"HTTP-Version\":\"HTTP/1.1\","+
            "\"Content-Length\":\"100\","+
            "\"Content-Type\":\"text/xml; charset=utf-8\"}";
        JSONObject jsonObject = HTTP.toJSONObject(httpStr);
        JSONObject expectedJsonObject = new JSONObject(expectedHTTPStr);
        /**
         * Not too easy for JSONObject to parse a string with embedded quotes.
         * For the sake of the test, add it here.
         */
        expectedJsonObject.put("SOAPAction","\"http://clearforest.com/Enlighten\"");
        Util.compareActualVsExpectedJsonObjects(jsonObject,expectedJsonObject);
    }

    /**
     * Call HTTP.toJSONObject() with a full response string including
     * response headers. 
     */
    @Test
    public void extendedHTTPResponse() {
        String httpStr = 
            "HTTP/1.1 200 OK\n"+
            "Content-Type: text/xml; charset=utf-8\n"+
            "Content-Length: 100\n";
        String expectedHTTPStr = 
            "{\"HTTP-Version\":\"HTTP/1.1\","+
            "\"Status-Code\":\"200\","+
            "\"Content-Length\":\"100\","+
            "\"Reason-Phrase\":\"OK\","+
            "\"Content-Type\":\"text/xml; charset=utf-8\"}";
        JSONObject jsonObject = HTTP.toJSONObject(httpStr);
        JSONObject expectedJsonObject = new JSONObject(expectedHTTPStr);
        Util.compareActualVsExpectedJsonObjects(jsonObject,expectedJsonObject);
    }

    /**
     * Call HTTP.toJSONObject() with a full POST request string including
     * response headers, then convert it back into an HTTP string.
     */
    @Test
    public void convertHTTPRequestToString() {
        String httpStr = 
            "POST /enlighten/calais.asmx HTTP/1.1\n"+
            "Host: api.opencalais.com\n"+
            "Content-Type: text/xml; charset=utf-8\n"+
            "Content-Length: 100";
        String expectedHTTPStr = 
            "{"+
            "\"Request-URI\":\"/enlighten/calais.asmx\","+
            "\"Host\":\"api.opencalais.com\","+
            "\"Method\":\"POST\","+
            "\"HTTP-Version\":\"HTTP/1.1\","+
            "\"Content-Length\":\"100\","+
            "\"Content-Type\":\"text/xml; charset=utf-8\"}";
        JSONObject jsonObject = HTTP.toJSONObject(httpStr);
        JSONObject expectedJsonObject = new JSONObject(expectedHTTPStr);
        String httpToStr = HTTP.toString(jsonObject);
        /**
         * JSONObject objects to crlfs and any trailing chars.
         * For the sake of the test, simplify the resulting string
         */
        httpToStr = httpToStr.replaceAll("("+HTTP.CRLF+HTTP.CRLF+")", "");
        httpToStr = httpToStr.replaceAll(HTTP.CRLF, "\n");
        JSONObject finalJsonObject = HTTP.toJSONObject(httpToStr);
        Util.compareActualVsExpectedJsonObjects(jsonObject,expectedJsonObject);
        Util.compareActualVsExpectedJsonObjects(finalJsonObject,expectedJsonObject);
    }

    /**
     * Call HTTP.toJSONObject() with a full response string including
     * response headers, then convert it back into an HTTP string.
     */
    @Test
    public void convertHTTPResponseToString() {
        String httpStr = 
                "HTTP/1.1 200 OK\n"+
                "Content-Type: text/xml; charset=utf-8\n"+
                "Content-Length: 100\n";
            String expectedHTTPStr = 
                "{\"HTTP-Version\":\"HTTP/1.1\","+
                "\"Status-Code\":\"200\","+
                "\"Content-Length\":\"100\","+
                "\"Reason-Phrase\":\"OK\","+
                "\"Content-Type\":\"text/xml; charset=utf-8\"}";
        JSONObject jsonObject = HTTP.toJSONObject(httpStr);
        JSONObject expectedJsonObject = new JSONObject(expectedHTTPStr);
        String httpToStr = HTTP.toString(jsonObject);
        /**
         * JSONObject objects to crlfs and any trailing chars.
         * For the sake of the test, simplify the resulting string
         */
        httpToStr = httpToStr.replaceAll("("+HTTP.CRLF+HTTP.CRLF+")", "");
        httpToStr = httpToStr.replaceAll(HTTP.CRLF, "\n");
        JSONObject finalJsonObject = HTTP.toJSONObject(httpToStr);
        Util.compareActualVsExpectedJsonObjects(jsonObject,expectedJsonObject);
        Util.compareActualVsExpectedJsonObjects(finalJsonObject,expectedJsonObject);
    }
}
