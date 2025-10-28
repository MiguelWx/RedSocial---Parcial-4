package redsocial.Util;

import org.graphstream.graph.Graph; 
import org.graphstream.graph.Node;
import org.graphstream.graph.implementations.SingleGraph;

import java.util.Map;

public class WeightedQuickUnionUF {
    private int[] parent;
    private int[] size;
    private int count;

    /**
     * Initializes an empty union-find data structure with
     * {@code n} elements {@code 0} through {@code n-1}.
     * Initially, each element is in its own set.
     *
     * @param  n the number of elements
     * @throws IllegalArgumentException if {@code n < 0}
     */
    public WeightedQuickUnionUF(int n) {
        count = n;
        parent = new int[n];
        size = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
            size[i] = 1;
        }
    }

    /**
     * Returns the number of sets.
     *
     * @return the number of sets (between {@code 1} and {@code n})
     */
    public int count() {
        return count;
    }

    /**
     * Returns the canonical element of the set containing element {@code p}.
     *
     * @param  p an element
     * @return the canonical element of the set containing {@code p}
     * @throws IllegalArgumentException unless {@code 0 <= p < n}
     */
    public int find(int p) {
        validate(p);
        while (p != parent[p])
            p = parent[p];
        return p;
    }


    public boolean connected(int p, int q) {
        return find(p) == find(q);
    }

    // validate that p is a valid index
    private void validate(int p) {
        int n = parent.length;
        if (p < 0 || p >= n) {
            throw new IllegalArgumentException("index " + p + " is not between 0 and " + (n-1));
        }
    }

    /**
     * Merges the set containing element {@code p} with the set
     * containing element {@code q}.
     *
     * @param  p one element
     * @param  q the other element
     * @throws IllegalArgumentException unless
     *         both {@code 0 <= p < n} and {@code 0 <= q < n}
     */
    public void union(int p, int q) {
        int rootP = find(p);
        int rootQ = find(q);
        if (rootP == rootQ) return;

        // make smaller root point to larger one
        if (size[rootP] < size[rootQ]) {
            parent[rootP] = rootQ;
            size[rootQ] += size[rootP];
        }
        else {
            parent[rootQ] = rootP;
            size[rootP] += size[rootQ];
        }
        count--;
    }

    /**
     * Reads an integer {@code n} and a sequence of pairs of integers
     * (between {@code 0} and {@code n-1}) from standard input, where each integer
     * in the pair represents some element;
     * if the elements are in different sets, merge the two sets
     * and print the pair to standard output.
     *
     * @param args the command-line arguments
     */

    public String imprimirArbol(){

        Node node = null;

        String mensaje = toString();

        Graph graph = new SingleGraph("Cluster de Amistades");

        graph.setAttribute("ui.stylesheet", "node { fill-color: lightpurple; size: 25px; text-size: 15px; }" 
        + "edge {fill-color: grey; size: 2px; }");

        for(int i = 0; i < parent.length; i++){

            node = graph.addNode(String.valueOf(i));

            node.setAttribute("ui.label", i);

        }

        graph.display();

        for(int i = 0; i < parent.length; i++){
        
            if( parent[i]!= i )

            graph.addEdge(i + "-" + parent[i], String.valueOf(i), String.valueOf(parent[i]));


        }


        return mensaje;
    }
    public String imprimirArbolConNombres(Map<Integer, String> indexToNombre) {
        Node node = null;
        String mensaje = toString();

        Graph graph = new SingleGraph("Cluster de Amistades (Union-Find)");

        graph.setAttribute("ui.stylesheet",
                "node {" +
                        "  size: 30px;" +
                        "  fill-mode: plain;" +
                        "  stroke-mode: plain;" +
                        "  stroke-color: black;" +
                        "  stroke-width: 2px;" +
                        "  text-size: 14px;" +
                        "  text-style: bold;" +
                        "  text-background-mode: rounded-box;" +
                        "  text-background-color: white;" +
                        "  text-padding: 3px;" +
                        "}" +
                        "edge {" +
                        "  size: 3px;" +
                        "  text-size: 12px;" +
                        "  text-background-mode: rounded-box;" +
                        "  text-background-color: white;" +
                        "  text-padding: 2px;" +
                        "}"
        );
        graph.setAttribute("ui.quality");
        graph.setAttribute("ui.antialias");

        // Crear nodos solo para índices que tienen perfil asignado
        for (int i = 0; i < parent.length; i++) {
            if (indexToNombre.containsKey(i)) {
                node = graph.addNode(String.valueOf(i));
                node.setAttribute("ui.label", "Nodo " + i);

                // Nodo raíz más grande y dorado
                if (parent[i] == i) {
                    node.setAttribute("ui.style", "fill-color: gold; size: 45px;");
                } else {
                    node.setAttribute("ui.style", "fill-color: lightblue;");
                }
                String nombre = indexToNombre.get(i);
                node.setAttribute("ui.label", nombre);
            }
        }

        // Agregar aristas del Union-Find (estructura de árbol)
        for (int i = 0; i < parent.length; i++) {
            if (indexToNombre.containsKey(i) && parent[i] != i) {
                if (indexToNombre.containsKey(parent[i])) {
                    try {
                        graph.addEdge(i + "-" + parent[i],
                                String.valueOf(i),
                                String.valueOf(parent[i]));
                    } catch (Exception e) {
                        // Arista ya existe o error, ignorar
                    }
                }
            }
        }

        System.out.println("\n=== Estadísticas Union-Find ===");
        System.out.println("Nodos totales: " + indexToNombre.size());
        System.out.println("Componentes conectados: " + count);
        System.out.println("================================\n");

        graph.display();
        return mensaje;
    }

     @Override
     public String toString(){
        
        String estadoArbol = "-".repeat(10) + "\n";
        
        estadoArbol += "Parent [ ] = " + java.util.Arrays.toString(parent) + "\n";
        estadoArbol += "Size [ ] = " + java.util.Arrays.toString(size) + "\n";

        estadoArbol += "-".repeat(10) + "\n";

        return estadoArbol;
    }


}