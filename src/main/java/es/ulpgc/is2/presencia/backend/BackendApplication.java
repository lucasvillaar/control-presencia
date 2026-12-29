package es.ulpgc.is2.presencia.backend;

import es.ulpgc.is2.presencia.backend.application.service.ClockingService;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteClockCorrectionRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteClockEventRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.web.ClockingRoutes;
import es.ulpgc.is2.presencia.backend.infrastructure.web.PresenceHttpServer;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;

/** Creates the adapters, connects them to the use cases and starts the server. */
public class BackendApplication {
    public static final int DEFAULT_PORT = 8080;
    public static final Path DEFAULT_DATABASE = Path.of("data", "presencia.db");

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        Path databaseFile = args.length > 1 ? Path.of(args[1]) : DEFAULT_DATABASE;

        PresenceHttpServer server = createServer(new SqliteDatabase(databaseFile), Clock.systemDefaultZone());
        int boundPort = server.start(port);
        System.out.println("Backend running on http://localhost:" + boundPort);
        System.out.println("Storing data at: " + databaseFile.toAbsolutePath());

        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
    }

    public static PresenceHttpServer createServer(SqliteDatabase database, Clock clock) {
        ClockingService clocking = new ClockingService(
                new SqlitePersonRepository(database),
                new SqliteClockEventRepository(database),
                new SqliteClockCorrectionRepository(database),
                clock);
        return new PresenceHttpServer(new ClockingRoutes(clocking).routes());
    }
}
