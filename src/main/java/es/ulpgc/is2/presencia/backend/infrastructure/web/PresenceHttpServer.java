package es.ulpgc.is2.presencia.backend.infrastructure.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.ulpgc.is2.presencia.backend.application.service.ConflictException;
import es.ulpgc.is2.presencia.backend.application.service.NotFoundException;
import es.ulpgc.is2.presencia.backend.domain.DomainException;
import es.ulpgc.is2.presencia.backend.domain.IncoherentClockEventException;
import es.ulpgc.is2.presencia.backend.domain.ScheduleNotAssignedException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

/**
 * Translates HTTP requests into calls to the routes, and errors into status
 * codes. It does not know the use cases, so adding routes does not change it.
 */
public class PresenceHttpServer {
    private static final System.Logger LOGGER = System.getLogger(PresenceHttpServer.class.getName());

    private final List<Route> routes;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private HttpServer server;

    public PresenceHttpServer(List<Route> routes) {
        this.routes = List.copyOf(routes);
    }

    /** There is no authentication, so only this computer can connect. */
    public int start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            dispatch(exchange, exchange.getRequestURI().getPath().replaceAll("/+$", ""));
        } catch (NotFoundException | ScheduleNotAssignedException e) {
            sendError(exchange, 404, e.getMessage());
        } catch (IncoherentClockEventException | ConflictException e) {
            sendError(exchange, 409, e.getMessage());
        } catch (JsonProcessingException e) {
            sendError(exchange, 400, "Malformed JSON body");
        } catch (DomainException | IllegalArgumentException e) {
            sendError(exchange, 400, e.getMessage());
        } catch (Exception e) {
            LOGGER.log(System.Logger.Level.ERROR, "Request failed: " + exchange.getRequestURI(), e);
            sendError(exchange, 500, "Internal server error");
        }
    }

    private void dispatch(HttpExchange exchange, String path) throws IOException {
        List<Route> candidates = routes.stream().filter(route -> route.matchesPath(path)).toList();
        if (candidates.isEmpty()) {
            sendError(exchange, 404, "Endpoint not found");
            return;
        }
        Optional<Route> route = candidates.stream()
                .filter(candidate -> candidate.matchesMethod(exchange.getRequestMethod()))
                .findFirst();
        if (route.isEmpty()) {
            sendError(exchange, 405, "Method not allowed");
            return;
        }
        Object result = route.get().invoke(
                path, exchange.getRequestURI().getRawQuery(), exchange.getRequestBody().readAllBytes());
        sendJson(exchange, route.get().successStatus(), result);
    }

    private void sendJson(HttpExchange exchange, int statusCode, Object payload) throws IOException {
        byte[] response = objectMapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, response.length);
        try (OutputStream body = exchange.getResponseBody()) {
            body.write(response);
        }
    }

    private void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        sendJson(exchange, statusCode, Map.of("error", message));
    }
}
