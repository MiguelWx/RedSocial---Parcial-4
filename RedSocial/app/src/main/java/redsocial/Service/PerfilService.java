package redsocial.Service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import redsocial.Interface.IPerfilService;
import redsocial.Model.Amistad;
import redsocial.Model.Perfil;
import redsocial.Util.TablaHash;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Servicio de gestión de perfiles con Tabla Hash.
 * - Almacena perfiles en TablaHash<UUID,Perfil>
 * - Provee CRUD básico y carga masiva desde JSON
 * - Si se pasa una instancia Amistades, sincroniza lazos (bidireccionales)
 */
public class PerfilService implements IPerfilService {
    private static final Logger logger = LogManager.getLogger(PerfilService.class);
    private final TablaHash<UUID, Perfil> tabla;

    // Constructor por defecto (capacidad por defecto en TablaHash)
    public PerfilService() {
        this.tabla = new TablaHash<>();
        logger.info("PerfilService inicializado con TablaHash");
    }

    // Constructor con capacidad inicial
    public PerfilService(int capacidadInicial) {
        this.tabla = new TablaHash<>(capacidadInicial);
        logger.info("PerfilService inicializado con capacidad {}", capacidadInicial);
    }

    // Crea un perfil nuevo (genera UUID internamente) y lo inserta en la TablaHash
    @Override
    public Perfil crearPerfil(String nombre, String genero, int edad) {
        logger.debug("Creando perfil: {}, {}, {}", nombre, genero, edad);
        Perfil p = new Perfil(null, nombre, genero, edad);
        tabla.put(p.getId(), p);
        logger.info("Perfil creado: {} (ID: {})", p.getNombre(), p.getId());
        return p;
    }

    // Crea o actualiza un perfil con ID explícito
    @Override
    public Perfil crearPerfilConId(UUID id, String nombre, String genero, int edad) {
        if (id == null) {
            logger.warn("ID nulo proporcionado, generando nuevo UUID");
            return crearPerfil(nombre, genero, edad);
        }
        if (tabla.containsKey(id)) {
            logger.warn("Perfil con ID {} ya existe, actualizando datos", id);
        }
        Perfil p = new Perfil(id, nombre, genero, edad);
        tabla.put(p.getId(), p);
        logger.info("Perfil creado con ID específico: {} (ID: {})", p.getNombre(), id);
        return p;
    }

    // Obtiene un perfil por su UUID (null si no existe)
    @Override
    public Perfil obtenerPerfil(UUID id) {
        if (id == null) {
            logger.warn("Intento de obtener perfil con ID nulo");
            return null;
        }
        Perfil p = tabla.get(id);
        if (p != null) {
            logger.trace("Perfil obtenido: {} (ID: {})", p.getNombre(), id);
        } else {
            logger.debug("Perfil no encontrado con ID: {}", id);
        }
        return p;
    }

    // Elimina un perfil de la TablaHash y lo devuelve (null si no existía)
    @Override
    public Perfil eliminarPerfil(UUID id) {
        if (id == null) {
            logger.warn("Intento de eliminar perfil con ID nulo");
            return null;
        }
        Perfil p = tabla.remove(id);
        if (p != null) {
            logger.info("Perfil eliminado: {} (ID: {})", p.getNombre(), id);
        } else {
            logger.debug("No se pudo eliminar, perfil no encontrado: {}", id);
        }
        return p;
    }

    // Devuelve todos los perfiles como lista
    @Override
    public List<Perfil> listarPerfiles() {
        List<Perfil> lista = new ArrayList<>();
        for (UUID k : tabla.keys()) {
            Perfil p = tabla.get(k);
            if (p != null) lista.add(p);
        }
        logger.debug("Listados {} perfiles", lista.size());
        return lista;
    }

    // Comprueba existencia por ID
    @Override
    public boolean existePerfil(UUID id) {
        return id != null && tabla.get(id) != null;
    }

    /**
     * Carga perfiles desde archivo JSON y opcionalmente sincroniza con Amistades.
     *
     * Flujo:
     * 1) Lee todo el archivo con BufferedReader (útil para archivos grandes)
     * 2) Extrae el array JSON de perfiles
     * 3) Primera pasada: crea todos los perfiles y registra en Amistades (si se pasó)
     * 4) Segunda pasada: guarda amistades pendientes en memoria y luego crea lazos
     *    bidireccionales vía amistades.generarLazo(...) evitando duplicados.
     *
     * @param archivo Ruta al archivo JSON
     * @param amistades Instancia para sincronizar lazos (puede ser null)
     */
    public void cargarDesdeJSON(Path archivo, Amistad amistades) throws IOException {
        logger.info("Iniciando carga desde archivo: {}", archivo);
        long startTime = System.currentTimeMillis();

        if (!Files.exists(archivo)) {
            logger.error("Archivo no encontrado: {}", archivo);
            throw new FileNotFoundException("Archivo no existe: " + archivo);
        }

        int perfilesCargados = 0;
        int errores = 0;
        int lazosCreados = 0;

        // Leer archivo de forma eficiente
        try (BufferedReader reader = Files.newBufferedReader(archivo)) {
            StringBuilder contenidoBuilder = new StringBuilder();
            String linea;
            while ((linea = reader.readLine()) != null) {
                contenidoBuilder.append(linea);
            }
            String contenido = contenidoBuilder.toString();

            logger.debug("Archivo leído, tamaño: {} bytes", contenido.length());

            // Localizar el array principal de objetos JSON
            int arrStart = contenido.indexOf('[');
            if (arrStart < 0) {
                int idx = contenido.indexOf("\"perfiles\"");
                if (idx >= 0) {
                    arrStart = contenido.indexOf('[', idx);
                }
            }

            if (arrStart < 0) {
                logger.error("Formato JSON inválido: no se encontró array de perfiles");
                throw new IOException("Formato JSON inválido: falta array de perfiles");
            }

            int arrEnd = findMatchingBracket(contenido, arrStart);
            if (arrEnd < 0) {
                logger.error("Formato JSON inválido: corchetes no balanceados");
                throw new IOException("Formato JSON inválido: corchetes no balanceados");
            }

            String arrayBlock = contenido.substring(arrStart + 1, arrEnd).trim();
            if (arrayBlock.isEmpty()) {
                logger.warn("Array de perfiles vacío");
                return;
            }

            // FASE 1: crear perfiles (sin amistades aplicadas aún)
            logger.info("FASE 1: Creando perfiles...");

            List<String> objetosList = splitJsonObjects(arrayBlock); // separar objetos JSON correctamente
            logger.debug("Procesando {} objetos JSON", objetosList.size());

            // Mapa temporal para guardar amistades que se aplicarán en la segunda fase
            Map<UUID, List<AmistadPendiente>> amistadesTemp = new HashMap<>();

            for (String obj : objetosList) {
                try {
                    String o = obj.trim();
                    if (!o.startsWith("{")) o = "{" + o;
                    if (!o.endsWith("}")) o = o + "}";

                    Map<String, String> campos = parseCamposJSON(o);

                    // Extraer campos básicos
                    String idStr = campos.get("id");
                    UUID id = (idStr == null || idStr.isEmpty())
                            ? UUID.randomUUID()
                            : UUID.fromString(stripQuotes(idStr));

                    String nombre = stripQuotes(campos.getOrDefault("nombre", "Desconocido"));
                    String genero = stripQuotes(campos.getOrDefault("genero", "N"));
                    int edad = parseIntSafe(campos.getOrDefault("edad", "0"));

                    // Crear perfil y guardarlo en la tabla
                    Perfil p = crearPerfilConId(id, nombre, genero, edad);

                    // Registrar en Amistades si se pasó la instancia
                    if (amistades != null) {
                        amistades.agregarPerfil(p);
                    }

                    // Almacenar bloque de amistades para procesarlo después
                    String amistadesBlock = campos.get("amistades_block");
                    if (amistadesBlock != null && !amistadesBlock.isEmpty()) {
                        List<AmistadPendiente> listaAmistades = parseAmistadesPendientes(amistadesBlock);
                        if (!listaAmistades.isEmpty()) {
                            amistadesTemp.put(id, listaAmistades);
                            logger.trace("Perfil {} tiene {} amistades pendientes", nombre, listaAmistades.size());
                        }
                    }

                    perfilesCargados++;
                } catch (Exception e) {
                    errores++;
                    logger.warn("Error procesando objeto: {}", e.getMessage());
                }
            }

            // FASE 2: crear lazos bidireccionales en Amistades (si se proporcionó)
            if (amistades != null && !amistadesTemp.isEmpty()) {
                logger.info("FASE 2: Sincronizando {} perfiles con amistades...", amistadesTemp.size());

                // Evitar duplicados usando un Set con clave ordenada de UUIDs
                Set<String> lazosCreados_set = new HashSet<>();

                for (Map.Entry<UUID, List<AmistadPendiente>> entry : amistadesTemp.entrySet()) {
                    UUID perfilId = entry.getKey();
                    List<AmistadPendiente> amistadesList = entry.getValue();

                    logger.trace("Procesando {} amistades para perfil {}", amistadesList.size(), perfilId);

                    for (AmistadPendiente amistad : amistadesList) {
                        try {
                            UUID amigoId = amistad.amigoId;
                            int calidad = amistad.calidad;

                            // Verificar existencia de ambos perfiles antes de enlazar
                            if (!existePerfil(perfilId)) {
                                logger.debug("Perfil origen no existe: {}", perfilId);
                                continue;
                            }
                            if (!existePerfil(amigoId)) {
                                logger.debug("Perfil destino no existe: {}", amigoId);
                                continue;
                            }

                            // clave única para evitar crear dos veces A-B y B-A
                            String clave = perfilId.compareTo(amigoId) < 0
                                    ? perfilId + "-" + amigoId
                                    : amigoId + "-" + perfilId;

                            if (!lazosCreados_set.contains(clave)) {
                                try {
                                    amistades.generarLazo(perfilId, amigoId, calidad);
                                    lazosCreados_set.add(clave);
                                    lazosCreados++;

                                    logger.trace("Lazo creado: {} <-> {} (calidad {})",
                                            perfilId, amigoId, calidad);
                                } catch (Exception ex) {
                                    logger.warn("Error en generarLazo: {}", ex.getMessage());
                                }
                            } else {
                                logger.trace("Lazo {} ya existe, saltando", clave);
                            }

                        } catch (Exception e) {
                            logger.warn("Error creando lazo: {}", e.getMessage());
                        }
                    }
                }

                logger.info("Lazos bidireccionales creados: {}", lazosCreados);
            } else if (amistades == null) {
                logger.warn("No se sincronizó con Amistades (instancia nula)");
            } else {
                logger.info("No hay amistades para sincronizar");
            }

        } catch (Exception e) {
            logger.error("Error general durante carga: {}", e.getMessage(), e);
            throw new IOException("Error cargando archivo: " + e.getMessage(), e);
        }

        long endTime = System.currentTimeMillis();
        logger.info("Carga completada en {} ms", (endTime - startTime));
        logger.info("Perfiles cargados: {}, Lazos creados: {}, Errores: {}",
                perfilesCargados, lazosCreados, errores);
    }

    // Versión antigua/compatibilidad: NDJSON sin sincronizar
    @Override
    public void cargarDesdeNDJSON(Path archivo) throws IOException {
        cargarDesdeJSON(archivo, null);
    }

    // ===== CLASE AUXILIAR: Amistad pendiente (durante carga) =====
    private static class AmistadPendiente {
        UUID amigoId;
        int calidad;

        AmistadPendiente(UUID amigoId, int calidad) {
            this.amigoId = amigoId;
            this.calidad = calidad;
        }
    }

    // Parsea el bloque de amistades y devuelve la lista de pendientes
    private List<AmistadPendiente> parseAmistadesPendientes(String amistadesBlock) {
        List<AmistadPendiente> resultado = new ArrayList<>();

        try {
            List<Map<String, String>> lista = parseArrayOfObjects(amistadesBlock);

            for (Map<String, String> mp : lista) {
                try {
                    String fid = stripQuotes(mp.get("id"));
                    int calidad = parseIntSafe(mp.getOrDefault("calidad", "3"));

                    if (fid != null && !fid.isEmpty()) {
                        UUID friendId = UUID.fromString(fid);
                        resultado.add(new AmistadPendiente(friendId, calidad));
                    }
                } catch (IllegalArgumentException e) {
                    logger.debug("UUID inválido en amistad, ignorando");
                }
            }
        } catch (Exception e) {
            logger.warn("Error parseando amistades: {}", e.getMessage());
        }

        return resultado;
    }

    // ===== MÉTODOS AUXILIARES DE PARSING =====

    // Separa correctamente los objetos dentro de un array JSON, manejando strings y anidamiento
    private List<String> splitJsonObjects(String arrayContent) {
        List<String> objetos = new ArrayList<>();
        int braceDepth = 0;
        int bracketDepth = 0;
        int start = 0;
        boolean inString = false;
        char prevChar = ' ';

        for (int i = 0; i < arrayContent.length(); i++) {
            char c = arrayContent.charAt(i);

            // Toggle de estado string (ignorar llaves dentro de strings)
            if (c == '"' && prevChar != '\\') {
                inString = !inString;
            }

            if (!inString) {
                if (c == '{') braceDepth++;
                else if (c == '}') braceDepth--;
                else if (c == '[') bracketDepth++;
                else if (c == ']') bracketDepth--;

                // Final de un objeto completo fuera de strings
                if (braceDepth == 0 && bracketDepth == 0 && c == '}') {
                    String obj = arrayContent.substring(start, i + 1).trim();
                    if (!obj.isEmpty()) {
                        objetos.add(obj);
                    }
                    // Avanzar al siguiente objeto (saltar comas/espacios)
                    start = i + 1;
                    while (start < arrayContent.length() &&
                            (arrayContent.charAt(start) == ',' ||
                                    Character.isWhitespace(arrayContent.charAt(start)))) {
                        start++;
                    }
                    i = start - 1; // ajustar índice del for
                }
            }

            prevChar = c;
        }

        return objetos;
    }

    // Parsea pares "clave":valor y extrae el bloque "amistades" si existe
    private Map<String, String> parseCamposJSON(String jsonObj) {
        Map<String, String> campos = new HashMap<>();

        // Extraer bloque amistades primero (si existe) para facilitar parseo de demás campos
        int amistadesIdx = jsonObj.indexOf("\"amistades\"");
        if (amistadesIdx >= 0) {
            int start = jsonObj.indexOf('[', amistadesIdx);
            if (start >= 0) {
                int end = findMatchingBracket(jsonObj, start);
                if (end > start) {
                    String block = jsonObj.substring(start, end + 1);
                    campos.put("amistades_block", block);
                    jsonObj = jsonObj.substring(0, amistadesIdx) + jsonObj.substring(end + 1);
                }
            }
        }

        // Extraer pares simples "clave":valor
        int pos = 0;
        while (true) {
            int q1 = jsonObj.indexOf('"', pos);
            if (q1 < 0) break;

            int q2 = jsonObj.indexOf('"', q1 + 1);
            if (q2 < 0) break;

            String key = jsonObj.substring(q1 + 1, q2);
            int colon = jsonObj.indexOf(':', q2);
            if (colon < 0) break;

            int valStart = colon + 1;
            while (valStart < jsonObj.length() && Character.isWhitespace(jsonObj.charAt(valStart))) {
                valStart++;
            }

            if (valStart >= jsonObj.length()) break;

            String value;
            if (jsonObj.charAt(valStart) == '"') {
                int vq = jsonObj.indexOf('"', valStart + 1);
                if (vq < 0) vq = jsonObj.length() - 1;
                value = jsonObj.substring(valStart, vq + 1);
                pos = vq + 1;
            } else {
                int end = valStart;
                while (end < jsonObj.length() &&
                        jsonObj.charAt(end) != ',' &&
                        jsonObj.charAt(end) != '}') {
                    end++;
                }
                value = jsonObj.substring(valStart, end).trim();
                pos = end + 1;
            }

            campos.put(key, value);
        }

        return campos;
    }

    // Parsea un array de objetos (por ejemplo el bloque amistades) y devuelve lista de mapas
    private List<Map<String, String>> parseArrayOfObjects(String arrayBlock) {
        List<Map<String, String>> lista = new ArrayList<>();
        if (arrayBlock == null || arrayBlock.length() < 2) return lista;

        String inner = arrayBlock.substring(1, arrayBlock.length() - 1).trim();
        if (inner.isEmpty()) return lista;

        String[] objetos = inner.split("\\},\\s*\\{");

        for (String obj : objetos) {
            String o = obj.trim();
            if (!o.startsWith("{")) o = "{" + o;
            if (!o.endsWith("}")) o = o + "}";

            Map<String, String> campos = parseCamposJSON(o);
            lista.add(campos);
        }

        return lista;
    }

    // Encuentra el corchete de cierre correspondiente a un '[' dado
    private int findMatchingBracket(String s, int pos) {
        int depth = 0;
        for (int i = pos; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    // Quita comillas envolventes si existen
    private String stripQuotes(String token) {
        if (token == null) return null;
        token = token.trim();
        if (token.startsWith("\"") && token.endsWith("\"") && token.length() >= 2) {
            return token.substring(1, token.length() - 1);
        }
        return token;
    }

    // Parse integer seguro (devuelve 0 si falla)
    private int parseIntSafe(String s) {
        try {
            return Integer.parseInt(stripQuotes(s));
        } catch (Exception e) {
            return 0;
        }
    }

}
