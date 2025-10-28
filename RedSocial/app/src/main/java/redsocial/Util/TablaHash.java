package redsocial.Util;

import java.util.*;

/**
 * Implementación genérica de una Tabla Hash (ADT) con encadenamiento para manejo de colisiones.
 * 
 * Características:
 * - Almacenamiento basado en listas enlazadas por índice (hash buckets)
 * - Operaciones principales O(1) promedio: put, get, remove, containsKey
 * - Expansión automática cuando se supera el factor de carga 
 * 
 * Ualmacena perfiles con clave UUID y valor Perfil.
 */
public class TablaHash<K, V> {
    
    /** Nodo interno de la tabla hash (lista encadenada). */
    private static class Entry<K, V> {
        final K key;
        V value;
        Entry<K, V> next;

        Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }

        @Override
        public int hashCode() {
            return Objects.hash(key, value);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Entry)) return false;
            Entry<?, ?> other = (Entry<?, ?>) o;
            return Objects.equals(this.key, other.key) && Objects.equals(this.value, other.value);
        }

        @Override
        public String toString() {
            return key + "=" + value;
        }
    }

    private Entry<K, V>[] buckets;
    private int size;
    private final double LOAD_FACTOR_MAX = 0.75;

    @SuppressWarnings("unchecked")
    public TablaHash(int capacidadInicial) {
        buckets = (Entry<K, V>[]) new Entry[capacidadInicial];
        size = 0;
    }

    public TablaHash() {
        this(16);
    }

    /** Calcula el índice para una clave. */
    private int indexFor(Object key) {
        int h = (key == null) ? 0 : key.hashCode();
        return Math.abs(h) % buckets.length;
    }

    /** Inserta o actualiza una entrada (O(1) promedio). */
    public void put(K key, V value) {
        int idx = indexFor(key);
        Entry<K, V> e = buckets[idx];
        for (; e != null; e = e.next) {
            if (Objects.equals(e.key, key)) {
                e.value = value;
                return;
            }
        }
        buckets[idx] = new Entry<>(key, value, buckets[idx]);
        size++;
        if ((double) size / buckets.length > LOAD_FACTOR_MAX) resize();
    }

    /** Obtiene el valor asociado a la clave. */
    public V get(K key) {
        int idx = indexFor(key);
        Entry<K, V> e = buckets[idx];
        while (e != null) {
            if (Objects.equals(e.key, key)) return e.value;
            e = e.next;
        }
        return null;
    }

    /** Verifica si existe una clave. */
    public boolean containsKey(K key) {
        return get(key) != null;
    }

    /** Elimina una clave-valor. */
    public V remove(K key) {
        int idx = indexFor(key);
        Entry<K, V> prev = null;
        Entry<K, V> e = buckets[idx];

        while (e != null) {
            if (Objects.equals(e.key, key)) {
                if (prev == null) buckets[idx] = e.next;
                else prev.next = e.next;
                size--;
                return e.value;
            }
            prev = e;
            e = e.next;
        }
        return null;
    }

    /** Redimensiona el arreglo base cuando el factor de carga es alto. */
    @SuppressWarnings("unchecked")
    private void resize() {
        Entry<K, V>[] oldBuckets = buckets;
        buckets = (Entry<K, V>[]) new Entry[oldBuckets.length * 2];
        size = 0;
        for (Entry<K, V> head : oldBuckets) {
            for (Entry<K, V> e = head; e != null; e = e.next) {
                put(e.key, e.value);
            }
        }
    }

    /** Devuelve una lista de todas las claves. */
    public List<K> keys() {
        List<K> lista = new ArrayList<>();
        for (Entry<K, V> head : buckets) {
            for (Entry<K, V> e = head; e != null; e = e.next) {
                lista.add(e.key);
            }
        }
        return lista;
    }

    /** Cantidad total de elementos almacenados. */
    public int size() {
        return size;
    }

    /** Limpia completamente la tabla. */
    public void clear() {
        Arrays.fill(buckets, null);
        size = 0;
    }

    /** Representación de la tabla hash (solo para depuración). */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        List<String> pares = new ArrayList<>();
        for (Entry<K, V> head : buckets) {
            for (Entry<K, V> e = head; e != null; e = e.next) {
                pares.add(e.toString());
            }
        }
        sb.append(String.join(", ", pares));
        sb.append("}");
        return sb.toString();
    }

    @Override
    public int hashCode() {
        return Objects.hash(Arrays.hashCode(buckets), size);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TablaHash)) return false;
        TablaHash<?, ?> other = (TablaHash<?, ?>) o;
        return this.size == other.size && Objects.equals(this.toString(), other.toString());
    }
}


