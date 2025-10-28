package redsocial.Model;

import java.util.*;

/**
 * Representa un perfil de usuario en la red social.
 */
public class Perfil {
    private final UUID id;                // identificador único del perfil
    private final String nombre;          // nombre del usuario
    private final String genero;          // género del usuario
    private final int edad;               // edad del usuario
    private final HashMap<UUID, Integer> amistades; // mapa: id de amigo -> calidad (1 a 5)

    // Constructor: crea un perfil con sus datos básicos
    public Perfil(UUID id, String nombre, String genero, int edad) {
        this.id = (id == null) ? UUID.randomUUID() : id;
        this.nombre = nombre;
        this.genero = genero;
        this.edad = edad;
        this.amistades = new HashMap<>();
    }

    // --- Getters ---
    public UUID getId() { 
        return id; 
    }
    public String getNombre() { 
        return nombre; 
    }
    public String getGenero() { 
        return genero; 
    }
    public int getEdad() { 
        return edad; 
    }

    // Agrega o actualiza una amistad con su calidad (1..5)
    public void agregarAmistad(UUID otroId, int calidad) {
        if (otroId == null) return;
        if (calidad < 1) calidad = 1;
        if (calidad > 5) calidad = 5;
        amistades.put(otroId, calidad);
    }

    // Elimina una amistad
    public void removerAmistad(UUID otroId) {
        amistades.remove(otroId);
    }

    // Verifica si otro perfil es amigo directo
    public boolean esAmigoDirecto(UUID otroId) {
        return amistades.containsKey(otroId);
    }

    // Devuelve la calidad de amistad (puede ser null)
    public Integer calidadCon(UUID otroId) {
        return amistades.get(otroId);
    }

    // Devuelve una lista con los IDs de los amigos
    public List<UUID> listaIdsAmigos() {
        return new ArrayList<>(amistades.keySet());
    }

    // Dos perfiles son iguales si tienen el mismo id
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Perfil)) return false;
        Perfil other = (Perfil) o;
        return this.id.equals(other.id);
    }

    // Crea un hash basado en el id del perfil
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // Devuelve un texto corto con la info del perfil
    @Override
    public String toString() {
        return "Perfil{" +
                "id=" + id +
                ", nombre='" + nombre + '\'' +
                ", genero='" + genero + '\'' +
                ", edad=" + edad +
                ", nAmigos=" + amistades.size() +
                '}';
    }
}

