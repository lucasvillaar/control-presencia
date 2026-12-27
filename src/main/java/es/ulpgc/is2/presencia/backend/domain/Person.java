package es.ulpgc.is2.presencia.backend.domain;

/** The team allows a schedule to be assigned to a whole group of people. */
public record Person(String id, String name, String team) {

    public Person {
        id = RequiredText.of(id, "Person id");
        name = RequiredText.of(name, "Person name");
        team = RequiredText.of(team, "Person team");
    }

    public boolean belongsTo(String otherTeam) {
        return team.equals(otherTeam);
    }
}
