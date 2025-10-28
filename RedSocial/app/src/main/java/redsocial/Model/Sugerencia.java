package redsocial.Model;

/**
 * Representa una sugerencia de amistad dentro de la red social.
 * Cada sugerencia asocia un perfil con un nivel de prioridad.
 */
public class Sugerencia {
    // Perfil sugerido
    public final Perfil perfil;

    // Nivel de prioridad asignado a la sugerencia
    public final int prioridad;

    // Constructor: inicializa con perfil y prioridad
    public Sugerencia(Perfil perfil, int prioridad) {
        this.perfil = perfil;
        this.prioridad = prioridad;
    }

    // Devuelve el perfil asociado a la sugerencia
    public Perfil getPerfil() { return perfil; }

    // Devuelve la prioridad de la sugerencia
    public int getPrioridad() { return prioridad; }

    /**
     * Retorna una representación en texto de la sugerencia,
     * mostrando el nombre, la prioridad, el género y la edad del perfil.
     */
    @Override
    public String toString() {
        return String.format("%s (★%d) - %s, %d años",
                perfil.getNombre(),
                prioridad,
                perfil.getGenero(),
                perfil.getEdad());
    }
}
