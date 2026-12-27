package es.ulpgc.is2.presencia.backend.domain;

/** The team allows a schedule to be assigned to a whole group of people. */
public record Person(String id, String name, String team) {

    public Person {
        id = requireText(id, "Person id");
        name = requireText(name, "Person name");
        team = requireText(team, "Person team");
    }

    public boolean belongsTo(String otherTeam) {
        return team.equals(otherTeam);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException(field + " is required");
        }
        return value.trim();
    }
}
