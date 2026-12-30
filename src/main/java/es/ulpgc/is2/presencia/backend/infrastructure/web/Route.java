package es.ulpgc.is2.presencia.backend.infrastructure.web;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Links a method and a path with the code that answers them. */
public record Route(String method, Pattern path, int successStatus, Handler handler) {

    public interface Handler {
        Object handle(Request request) throws IOException;
    }

    /** The template may contain a single placeholder, such as {personId}. */
    public static Route of(String method, String template, int successStatus, Handler handler) {
        return new Route(method, Pattern.compile(template.replaceAll("\\{[^/]+}", "([^/]+)")), successStatus, handler);
    }

    boolean matchesPath(String requestPath) {
        return path.matcher(requestPath).matches();
    }

    boolean matchesMethod(String requestMethod) {
        return method.equalsIgnoreCase(requestMethod);
    }

    Object invoke(String requestPath, String query, byte[] body) throws IOException {
        Matcher matcher = path.matcher(requestPath);
        String parameter = matcher.matches() && matcher.groupCount() > 0 ? matcher.group(1) : null;
        return handler.handle(new Request(parameter, query, body));
    }
}
