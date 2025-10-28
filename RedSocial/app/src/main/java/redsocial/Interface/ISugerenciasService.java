package redsocial.Interface;

import redsocial.Model.Sugerencia;

import java.util.List;
import java.util.UUID;

/**
 * Interfaz para el servicio de sugerencias de amigos.
 * Implementa el motor FoF (Friend of Friend) con priorización inteligente.
 */
public interface ISugerenciasService {
    List<Sugerencia> sugerirAmigos(UUID userId, String filtroGenero, int edadMin, int edadMax);
    List<Sugerencia> sugerirAmigos(UUID userId);
    int contarSugerenciasPosibles(UUID userId);
}