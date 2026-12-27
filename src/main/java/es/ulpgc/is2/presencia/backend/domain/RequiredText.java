package es.ulpgc.is2.presencia.backend.domain;

final class RequiredText {

    private RequiredText() {
    }

    static String of(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException(field + " is required");
        }
        return value.trim();
    }
}
