package redsocial.Model;

import redsocial.Util.TablaHash;
import redsocial.Util.WeightedQuickUnionUF;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

/**
 * Implementación del servicio Amistades sin AtomicInteger.
 * - Usa int nextIndex (no thread-safe)
 * - TablaHash<UUID, Perfil> como almacenamiento principal
 * - Mapeo estable UUID -> índice para WeightedQuickUnionUF
 */
public class Amistad {
    // Tabla principal que guarda los perfiles (clave: UUID, valor: Perfil)
    private final TablaHash<UUID, Perfil> tablaPerfiles;
    // Mapa para convertir UUID -> índice entero estable (para union-find)
    private final Map<UUID, Integer> uuidToIndex;
    // Lista para recuperar UUID a partir de un índice
    private final List<UUID> indexToUuid;
    // contador de índices (no es thread-safe)
    private int nextIndex;                 // simple entero en lugar de AtomicInteger
    // estructura Union-Find para componentes conectados
    private WeightedQuickUnionUF unionFind;
    // capacidad actual del union-find
    private int ufCapacity;
    // logger para mensajes
    private static final Logger logger = LogManager.getLogger(Amistad.class);

    // Constructor: inicializa estructuras y UF con capacidad inicial
    public Amistad(int capacidadInicial) {
        if (capacidadInicial < 2) capacidadInicial = 4;
        this.tablaPerfiles = new TablaHash<>();
        this.uuidToIndex = new HashMap<>();
        this.indexToUuid = new ArrayList<>();
        this.nextIndex = 0;                 // inicia en 0
        this.ufCapacity = capacidadInicial;
        this.unionFind = new WeightedQuickUnionUF(ufCapacity);
        logger.info("Amistades inicializado con capacidad {}", capacidadInicial);
    }

    // ---------------- funciones auxiliares ----------------

    // Forzar calidad dentro del rango 1..5
    private int clampCalidad(int calidad) {
        if (calidad < 1) return 1;
        if (calidad > 5) return 5;
        return calidad;
    }

    /**
     * Asigna índice estable si hace falta y devuelve el índice.
     * NOTA: no es thread-safe (no usamos AtomicInteger ni synchronized).
     */
    private int ensureIndex(UUID id) {
        Integer idx = uuidToIndex.get(id);
        if (idx != null) return idx;

        int newIdx = nextIndex;   // leer
        nextIndex = nextIndex + 1; // incrementar (simple)

        uuidToIndex.put(id, newIdx);
        indexToUuid.add(id);

        // Si excede la capacidad, reconstruir union-find con mayor tamaño
        if (newIdx >= ufCapacity) {
            int nueva = Math.max(ufCapacity * 2, newIdx + 1);
            logger.info("UF capacity insuficiente, rebuild a {}", nueva);
            rebuildUnionFind(nueva);
        }
        return newIdx;
    }

    // Reconstruye el union-find copiando las uniones actuales (cuando se agranda)
    private void rebuildUnionFind(int nuevaCapacidad) {
        WeightedQuickUnionUF nuevo = new WeightedQuickUnionUF(nuevaCapacidad);
        for (UUID id : tablaPerfiles.keys()) {
            Perfil p = tablaPerfiles.get(id);
            Integer i = uuidToIndex.get(id);
            if (i == null) continue;
            for (UUID fid : p.listaIdsAmigos()) {
                Integer j = uuidToIndex.get(fid);
                if (j != null) nuevo.union(i, j);
            }
        }
        this.unionFind = nuevo;
        this.ufCapacity = nuevaCapacidad;
    }

    // ---------------- operaciones públicas ----------------

    // Crea un perfil nuevo y lo agrega al sistema
    public Perfil crearPerfil(String nombre, String genero, int edad) {
        Perfil p = new Perfil(UUID.randomUUID(), nombre, genero, edad);
        agregarPerfil(p);
        return p;
    }

    // Agrega un perfil existente (verifica nulos y duplicados)
    public void agregarPerfil(Perfil perfil) {
        if (perfil == null) {
            logger.warn("Intento agregar perfil nulo");
            return;
        }
        if (tablaPerfiles.get(perfil.getId()) != null) {
            logger.warn("Perfil ya existe: {}", perfil.getId());
            return;
        }
        tablaPerfiles.put(perfil.getId(), perfil);
        ensureIndex(perfil.getId()); // asignar índice para UF
        logger.info("Perfil agregado: {}", perfil.getNombre());
    }

    // Genera lazo (amistad) bidireccional entre idA e idB con calidad (1..5)
    public void generarLazo(UUID idA, UUID idB, int calidad) {
        if (idA == null || idB == null) throw new IllegalArgumentException("ids nulos");
        if (idA.equals(idB)) {
            logger.warn("No se permite auto-la conexión");
            return;
        }
        Perfil a = tablaPerfiles.get(idA);
        Perfil b = tablaPerfiles.get(idB);
        if (a == null || b == null) throw new IllegalArgumentException("Perfil inexistente");

        int c = clampCalidad(calidad);
        a.agregarAmistad(idB, c); // añadir en A
        b.agregarAmistad(idA, c); // añadir en B

        int ia = ensureIndex(idA);
        int ib = ensureIndex(idB);
        unionFind.union(ia, ib); // unir en UF

        logger.info("Lazo creado {} <-> {} (calidad={})", a.getNombre(), b.getNombre(), c);
    }

    // Comprueba si dos UUID están en el mismo componente (conectados directa o indirectamente)
    public boolean estanConectados(UUID idA, UUID idB) {
        if (idA == null || idB == null) return false;
        if (tablaPerfiles.get(idA) == null || tablaPerfiles.get(idB) == null) return false;
        Integer ia = uuidToIndex.get(idA);
        Integer ib = uuidToIndex.get(idB);
        if (ia == null || ib == null) return false;
        return unionFind.connected(ia, ib); // asumimos 'connected' disponible
    }

    // Muestra los amigos de un perfil ordenados por calidad y luego por nombre
    public void mostrarAmigos(UUID idPerfil) {
        Perfil perfil = tablaPerfiles.get(idPerfil);
        if (perfil == null) {
            System.out.println("Perfil no encontrado.");
            return;
        }

        // Comparador: primero por calidad descendente, luego por nombre ascendente
        Comparator<UUID> comp = (u1, u2) -> {
            Integer q1 = perfil.calidadCon(u1);
            Integer q2 = perfil.calidadCon(u2);
            int c = Integer.compare(q2 == null ? 0 : q2, q1 == null ? 0 : q1);
            if (c != 0) return c;
            Perfil p1 = tablaPerfiles.get(u1);
            Perfil p2 = tablaPerfiles.get(u2);
            if (p1 == null || p2 == null) return 0;
            return p1.getNombre().compareToIgnoreCase(p2.getNombre());
        };

        PriorityQueue<UUID> pq = new PriorityQueue<>(comp);
        for (UUID fid : perfil.listaIdsAmigos()) pq.add(fid);

        System.out.println("\nAmigos de " + perfil.getNombre() + " (ordenados por calidad):");
        while (!pq.isEmpty()) {
            UUID fid = pq.poll();
            Integer calidad = perfil.calidadCon(fid);
            Perfil amigo = tablaPerfiles.get(fid);
            if (amigo != null) {
                System.out.println(" - " + amigo.getNombre() + " → " + (calidad == null ? "?" : calidad) + " estrellas");
            }
        }
    }

    // Visualiza el cluster: construye mapa índice->nombre y delega a unionFind para imprimir
    public void mostrarClusterVisual() {
        logger.info("Solicitando visualización (UnionFind)...");
        try {
            // Pasar mapeo de índices a nombres
            Map<Integer, String> indexToNombre = new HashMap<>();
            for (int i = 0; i < indexToUuid.size(); i++) {
                UUID uuid = indexToUuid.get(i);
                Perfil p = tablaPerfiles.get(uuid);
                if (p != null) {
                    indexToNombre.put(i, p.getNombre());
                }
            }

            String s = unionFind.imprimirArbolConNombres(indexToNombre);
            if (s != null && !s.isEmpty()) logger.debug("UF:\n" + s);
        } catch (Throwable t) {
            logger.error("Error visualizando cluster: {}", t.toString());
        }
    }

    // Devuelve colección inmodificable con todos los perfiles registrados
    public Collection<Perfil> getPerfiles() {
        List<Perfil> out = new ArrayList<>();
        for (UUID k : tablaPerfiles.keys()) out.add(tablaPerfiles.get(k));
        return Collections.unmodifiableCollection(out);
    }

    // Exporta todas las aristas (amistades) en formato "idA,idB,calidad"
    public List<String> exportarAristas() {
        List<String> out = new ArrayList<>();
        for (UUID id : tablaPerfiles.keys()) {
            Perfil p = tablaPerfiles.get(id);
            for (UUID fid : p.listaIdsAmigos()) {
                Integer c = p.calidadCon(fid);
                out.add(id.toString() + "," + fid.toString() + "," + (c == null ? 0 : c));
            }
        }
        return out;
    }

    // Igualdad basada en IDs de perfiles y capacidad UF (estado observable del ADT)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Amistad)) return false;
        Amistad other = (Amistad) o;
        if (this.ufCapacity != other.ufCapacity) return false;
        Set<UUID> s1 = new HashSet<>(this.tablaPerfiles.keys());
        Set<UUID> s2 = new HashSet<>(other.tablaPerfiles.keys());
        return s1.equals(s2);
    }

    // Hash code basado en ufCapacity y los UUIDs almacenados
    @Override
    public int hashCode() {
        int h = Objects.hash(ufCapacity);
        for (UUID id : tablaPerfiles.keys()) h = h * 31 + id.hashCode();
        return h;
    }

    // ToString conciso con número de perfiles, capacidad y siguiente índice
    @Override
    public String toString() {
        return "Amistades{" +
                "nPerfiles=" + tablaPerfiles.size() +
                ", ufCapacity=" + ufCapacity +
                ", nextIndex=" + nextIndex +
                '}';
    }
}

