package es.ulpgc.is2.presencia.backend;

import es.ulpgc.is2.presencia.backend.application.port.out.ClockEventRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.HolidayRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.application.port.out.ScheduleRepository;
import es.ulpgc.is2.presencia.backend.application.service.AttendanceService;
import es.ulpgc.is2.presencia.backend.application.service.ClockingService;
import es.ulpgc.is2.presencia.backend.application.service.HolidayService;
import es.ulpgc.is2.presencia.backend.application.service.PersonService;
import es.ulpgc.is2.presencia.backend.application.service.ScheduleFinder;
import es.ulpgc.is2.presencia.backend.application.service.ScheduleService;
import es.ulpgc.is2.presencia.backend.domain.AttendanceEvaluator;
import es.ulpgc.is2.presencia.backend.infrastructure.SampleData;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteClockCorrectionRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteClockEventRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteHolidayRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteJustificationRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.web.ClockingRoutes;
import es.ulpgc.is2.presencia.backend.infrastructure.web.HolidayRoutes;
import es.ulpgc.is2.presencia.backend.infrastructure.web.PresenceHttpServer;
import es.ulpgc.is2.presencia.backend.infrastructure.web.QueryRoutes;
import es.ulpgc.is2.presencia.backend.infrastructure.web.ReviewRoutes;
import es.ulpgc.is2.presencia.backend.infrastructure.web.Route;
import es.ulpgc.is2.presencia.backend.infrastructure.web.ScheduleRoutes;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

/** Creates the adapters, connects them to the use cases and starts the server. */
public class BackendApplication {
    public static final int DEFAULT_PORT = 8080;
    public static final Path DEFAULT_DATABASE = Path.of("data", "presencia.db");
    public static final Duration TOLERANCE = Duration.ofMinutes(5);

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        Path databaseFile = args.length > 1 ? Path.of(args[1]) : DEFAULT_DATABASE;

        SqliteDatabase database = new SqliteDatabase(databaseFile);
        Clock clock = Clock.systemDefaultZone();
        if (sampleDataFor(database).loadIfEmpty(LocalDate.now(clock))) {
            System.out.println("Empty database: sample data loaded");
        }
        PresenceHttpServer server = createServer(database, clock);
        int boundPort = server.start(port);
        System.out.println("Backend running on http://localhost:" + boundPort);
        System.out.println("Storing data at: " + databaseFile.toAbsolutePath());

        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
    }

    private static SampleData sampleDataFor(SqliteDatabase database) {
        return new SampleData(new SqlitePersonRepository(database), new SqliteScheduleRepository(database),
                new SqliteScheduleAssignmentRepository(database), new SqliteHolidayRepository(database));
    }

    public static PresenceHttpServer createServer(SqliteDatabase database, Clock clock) {
        PersonRepository people = new SqlitePersonRepository(database);
        ClockEventRepository events = new SqliteClockEventRepository(database);
        ScheduleRepository schedules = new SqliteScheduleRepository(database);
        ScheduleAssignmentRepository assignments = new SqliteScheduleAssignmentRepository(database);
        HolidayRepository holidays = new SqliteHolidayRepository(database);

        ClockingService clocking = new ClockingService(
                people, events, new SqliteClockCorrectionRepository(database), clock);
        AttendanceService attendance = new AttendanceService(
                people, events, new SqliteJustificationRepository(database),
                new ScheduleFinder(schedules, assignments, holidays),
                new AttendanceEvaluator(TOLERANCE), clock);

        ScheduleService scheduling = new ScheduleService(schedules, assignments, people, clock);

        List<Route> routes = Stream.of(
                new ClockingRoutes(clocking).routes(),
                new QueryRoutes(new PersonService(people), attendance).routes(),
                new ScheduleRoutes(scheduling, scheduling).routes(),
                new ReviewRoutes(clocking, attendance).routes(),
                new HolidayRoutes(new HolidayService(holidays)).routes()
        ).flatMap(List::stream).toList();
        return new PresenceHttpServer(routes);
    }
}
