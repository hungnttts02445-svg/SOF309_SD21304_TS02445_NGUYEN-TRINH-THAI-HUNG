package controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Hạ tầng dùng chung cho unit test controller:
 * - mock HttpServletRequest / HttpServletResponse / HttpSession
 * - đọc JSON body từ request, bắt JSON trả về từ response
 * - inject mock DAO vào field private của controller
 */
final class ServletTestSupport {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ServletTestSupport() {
    }

    static void inject(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Không inject được field '" + fieldName + "'", e);
        }
    }

    static Session session() {
        return new Session();
    }

    static Request request(String uri, String jsonBody) {
        return request(uri, jsonBody, session());
    }

    static Request request(String uri, String jsonBody, Session session) {
        HttpServletRequest req = mock(HttpServletRequest.class);
        try {
            lenient().when(req.getRequestURI()).thenReturn(uri);
            lenient().when(req.getReader()).thenAnswer(invocation ->
                    new BufferedReader(new StringReader(jsonBody == null ? "" : jsonBody)));
        } catch (IOException e) {
            throw new IllegalStateException("Không mock được request body", e);
        }
        lenient().when(req.getSession()).thenReturn(session.mock);
        lenient().when(req.getSession(anyBoolean())).thenReturn(session.mock);
        return new Request(req, session);
    }

    static Response response() {
        HttpServletResponse resp = mock(HttpServletResponse.class);
        StringWriter output = new StringWriter();
        PrintWriter writer = new PrintWriter(output);
        try {
            lenient().when(resp.getWriter()).thenReturn(writer);
        } catch (IOException e) {
            throw new IllegalStateException("Không mock được response writer", e);
        }
        AtomicInteger status = new AtomicInteger(200);
        lenient().doAnswer(invocation -> {
            status.set(invocation.getArgument(0));
            return null;
        }).when(resp).setStatus(anyInt());
        return new Response(resp, output, writer, status);
    }

    /** Response mà client đã ngắt kết nối: getWriter() ném IOException. */
    static HttpServletResponse responseWithBrokenWriter() throws IOException {
        HttpServletResponse resp = mock(HttpServletResponse.class);
        when(resp.getWriter()).thenThrow(new IOException("client disconnected"));
        return resp;
    }

    static final class Session {
        final HttpSession mock = mock(HttpSession.class);
        private final Map<String, Object> attributes = new HashMap<>();
        private boolean invalidated;

        private Session() {
            lenient().when(mock.getAttribute(anyString()))
                    .thenAnswer(invocation -> attributes.get(invocation.getArgument(0)));
            lenient().doAnswer(invocation -> {
                attributes.put(invocation.getArgument(0), invocation.getArgument(1));
                return null;
            }).when(mock).setAttribute(anyString(), any());
            lenient().doAnswer(invocation -> {
                attributes.clear();
                invalidated = true;
                return null;
            }).when(mock).invalidate();
        }

        Object get(String name) {
            return attributes.get(name);
        }

        void put(String name, Object value) {
            attributes.put(name, value);
        }

        boolean isInvalidated() {
            return invalidated;
        }
    }

    static final class Request {
        final HttpServletRequest mock;
        final Session session;

        private Request(HttpServletRequest mock, Session session) {
            this.mock = mock;
            this.session = session;
        }

        Request withParameter(String name, String value) {
            when(mock.getParameter(name)).thenReturn(value);
            return this;
        }

        Request withMethod(String method) {
            when(mock.getMethod()).thenReturn(method);
            return this;
        }
    }

    static final class Response {
        final HttpServletResponse mock;
        private final StringWriter output;
        private final PrintWriter writer;
        private final AtomicInteger status;

        private Response(HttpServletResponse mock, StringWriter output, PrintWriter writer, AtomicInteger status) {
            this.mock = mock;
            this.output = output;
            this.writer = writer;
            this.status = status;
        }

        int status() {
            writer.flush();
            return status.get();
        }

        String body() {
            writer.flush();
            return output.toString();
        }

        JsonNode json() {
            try {
                return MAPPER.readTree(body());
            } catch (Exception e) {
                throw new AssertionError("Response không phải JSON hợp lệ: " + body(), e);
            }
        }
    }
}
