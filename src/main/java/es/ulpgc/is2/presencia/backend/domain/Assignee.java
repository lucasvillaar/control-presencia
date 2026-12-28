package es.ulpgc.is2.presencia.backend.domain;

/** Who receives a schedule: a single person or everyone in a team. */
public sealed interface Assignee {

    boolean includes(Person person);

    /** The higher the value, the more the assignment prevails over others. */
    int specificity();

    record Individual(String personId) implements Assignee {
        public Individual {
            personId = RequiredText.of(personId, "Assigned person id");
        }

        @Override
        public boolean includes(Person person) {
            return person.id().equals(personId);
        }

        @Override
        public int specificity() {
            return 2;
        }
    }

    record Team(String name) implements Assignee {
        public Team {
            name = RequiredText.of(name, "Assigned team");
        }

        @Override
        public boolean includes(Person person) {
            return person.belongsTo(name);
        }

        @Override
        public int specificity() {
            return 1;
        }
    }
}
