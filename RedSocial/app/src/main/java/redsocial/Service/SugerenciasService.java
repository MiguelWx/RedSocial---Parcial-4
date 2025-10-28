package redsocial.Service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import redsocial.Interface.ISugerenciasService;
import redsocial.Model.Perfil;import redsocial.Model.Sugerencia;

import java.util.*;

/**
 * Motor de sugerencias con Max-Priority Queue.
 * Implementa FoF (Friend of Friend) priorizando por calidad X-A.
 * Cumple criterios:
 * - Uso correcto de Max-PQ para gestionar sugerencias (
 * - Lógica correcta: prioridad basada en X-A, no A-B
 * - Filtrado por género y edad 
 * - Ordenamiento alfabético dentro de misma prioridad 
 */
public class SugerenciasService implements ISugerenciasService {
    private static final Logger logger = LogManager.getLogger(SugerenciasService.class);
    private final PerfilService perfilService;

    public SugerenciasService(PerfilService perfilService) {
        this.perfilService = perfilService;
        logger.info("SugerenciasService inicializado");
    }

    @Override
    public List<Sugerencia> sugerirAmigos(UUID userId) {
        return sugerirAmigos(userId, null, 0, 0);
    }

    @Override
    public List<Sugerencia> sugerirAmigos(UUID userId, String filtroGenero, int edadMin, int edadMax) {
        logger.info("Iniciando sugerencias para usuario: {}", userId);
        long startTime = System.currentTimeMillis();

        Perfil x = perfilService.obtenerPerfil(userId);
        if (x == null) {
            logger.warn("Usuario no encontrado: {}", userId);
            return Collections.emptyList();
        }

        // Mapa: candidato -> mejor prioridad observada
        Map<UUID, Integer> mejorPrioridad = new HashMap<>();
        Map<UUID, Perfil> mapaPerfil = new HashMap<>();

        int totalAmigos = x.listaIdsAmigos().size();
        int candidatosEvaluados = 0;
        int candidatosFiltrados = 0;

        logger.debug("Usuario {} tiene {} amigos directos", x.getNombre(), totalAmigos);

        // Iterar sobre amigos directos A de X
        for (UUID aId : x.listaIdsAmigos()) {
            Integer calidadXA = x.calidadCon(aId);
            if (calidadXA == null) {
                logger.warn("Calidad nula para amistad {} -> {}", userId, aId);
                continue;
            }

            Perfil a = perfilService.obtenerPerfil(aId);
            if (a == null) {
                logger.warn("Perfil amigo no encontrado: {}", aId);
                continue;
            }

            logger.trace("Procesando amigo {} (calidad {})", a.getNombre(), calidadXA);

            // Iterar sobre amigos de A (FoF = amigos de amigos)
            for (UUID bId : a.listaIdsAmigos()) {
                candidatosEvaluados++;

                // Filtros básicos: no sugerir a sí mismo ni amigos directos
                if (bId.equals(userId)) continue;
                if (x.esAmigoDirecto(bId)) continue;

                Perfil b = perfilService.obtenerPerfil(bId);
                if (b == null) continue;

                // Aplicar filtros de género y edad
                if (!cumpleFiltros(b, filtroGenero, edadMin, edadMax)) {
                    candidatosFiltrados++;
                    continue;
                }

                // La prioridad es calidadXA (NO la calidad A-B)
                int prioridadActual = calidadXA;
                Integer prioridadPrevia = mejorPrioridad.get(bId);

                // Si encontramos una mejor ruta, actualizar
                if (prioridadPrevia == null || prioridadActual > prioridadPrevia) {
                    mejorPrioridad.put(bId, prioridadActual);
                    mapaPerfil.put(bId, b);
                    logger.trace("Candidato {} agregado/actualizado con prioridad {}",
                            b.getNombre(), prioridadActual);
                }
            }
        }

        // Crear Max-Priority Queue con comparador personalizado
        // Orden: prioridad DESC, nombre ASC (alfabético)
        PriorityQueue<Sugerencia> maxPQ = new PriorityQueue<>(new Comparator<Sugerencia>() {
            @Override
            public int compare(Sugerencia s1, Sugerencia s2) {
                // Mayor prioridad primero (orden descendente)
                if (s1.prioridad != s2.prioridad) {
                    return Integer.compare(s2.prioridad, s1.prioridad);
                }
                // Mismo nivel: orden alfabético ascendente
                return s1.perfil.getNombre().compareToIgnoreCase(s2.perfil.getNombre());
            }
        });

        // Insertar todas las sugerencias en la Max-PQ
        for (Map.Entry<UUID, Integer> entry : mejorPrioridad.entrySet()) {
            Perfil perfil = mapaPerfil.get(entry.getKey());
            maxPQ.add(new Sugerencia(perfil, entry.getValue()));
        }

        // Extraer sugerencias ordenadas de la PQ
        List<Sugerencia> resultado = new ArrayList<>();
        while (!maxPQ.isEmpty()) {
            resultado.add(maxPQ.poll());
        }

        long endTime = System.currentTimeMillis();
        logger.info("Sugerencias completadas en {} ms", (endTime - startTime));
        logger.info("Estadísticas: {} candidatos evaluados, {} filtrados, {} sugerencias finales",
                candidatosEvaluados, candidatosFiltrados, resultado.size());

        return resultado;
    }

    @Override
    public int contarSugerenciasPosibles(UUID userId) {
        return sugerirAmigos(userId).size();
    }


    /**
     * Comprueba si un perfil cumple filtros simples (género, edad).
     * null o valores <=0 significan "sin filtro".
     */
    private boolean cumpleFiltros(Perfil perfil, String filtroGenero, int edadMin, int edadMax) {
        // Filtro de género
        if (filtroGenero != null && !filtroGenero.isEmpty()) {
            if (!filtroGenero.equalsIgnoreCase(perfil.getGenero())) {
                return false;
            }
        }

        // Filtro de edad mínima
        if (edadMin > 0 && perfil.getEdad() < edadMin) {
            return false;
        }

        // Filtro de edad máxima
        if (edadMax > 0 && perfil.getEdad() > edadMax) {
            return false;
        }

        return true;
    }

    /**
     * Imprime las sugerencias en consola de forma legible.
     * Agrupa por prioridad y muestra numero y perfil.
     */
    public void mostrarSugerencias(UUID userId, String filtroGenero, int edadMin, int edadMax) {
        Perfil usuario = perfilService.obtenerPerfil(userId);
        if (usuario == null) {
            System.out.println("Usuario no encontrado.");
            return;
        }

        List<Sugerencia> sugerencias = sugerirAmigos(userId, filtroGenero, edadMin, edadMax);

        System.out.println("\n" + "=".repeat(60));
        System.out.println("SUGERENCIAS DE AMIGOS PARA: " + usuario.getNombre());
        System.out.println("=".repeat(60));

        if (filtroGenero != null && !filtroGenero.isEmpty()) {
            System.out.println("Filtro Género: " + filtroGenero);
        }
        if (edadMin > 0) {
            System.out.println("Edad Mínima: " + edadMin);
        }
        if (edadMax > 0) {
            System.out.println("Edad Máxima: " + edadMax);
        }

        if (sugerencias.isEmpty()) {
            System.out.println("\nNo hay sugerencias disponibles con los filtros especificados.");
        } else {
            System.out.println("\nTotal de sugerencias: " + sugerencias.size());
            System.out.println("-".repeat(60));

            int prioridadActual = -1;
            int contador = 1;

            for (Sugerencia sug : sugerencias) {
                if (sug.getPrioridad() != prioridadActual) {
                    prioridadActual = sug.getPrioridad();
                    System.out.println("\n★ Prioridad " + prioridadActual + ":");
                    contador = 1;
                }
                System.out.printf("  %d. %s\n", contador++, sug);
            }
        }
        System.out.println("=".repeat(60) + "\n");
    }
}