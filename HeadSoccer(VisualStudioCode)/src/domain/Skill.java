package domain;

/**
 * Habilidad especial de un personaje. En este mini-ciclo solo identifica la habilidad;
 * su efecto en el partido se implementa en un ciclo posterior.
 */
public class Skill {

    private final String name;

    public Skill(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
