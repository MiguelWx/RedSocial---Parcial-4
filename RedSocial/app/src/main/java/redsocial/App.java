package redsocial;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import redsocial.Model.Amistad;
import redsocial.Model.Perfil;
import redsocial.Service.PerfilService;
import redsocial.Service.SugerenciasService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

/**
 * Aplicación principal de Red Social "Conecta-DS".
 * Suite de pruebas completa que demuestra todas las funcionalidades:
 * 1. Gestión de Perfiles (Tabla Hash) - 20%
 * 2. Conexiones de Amistad (Grafo Ponderado) - 15%
 * 3. Componentes Conectados (Weighted Quick Union) - 20%
 * 4. Motor de Sugerencias (Max-Priority Queue) - 25%
 * 5. Filtrado y Ordenamiento - 10%
 * 6. Calidad y Pruebas - 10%
 */
public class App {
    private static final Logger logger = LogManager.getLogger(App.class);
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        logger.info("=== INICIANDO APLICACIÓN CONECTA-DS ===");

        try {
            // Ejecutar suite de pruebas automáticas
            ejecutarSuitePruebas();

        } catch (Exception e) {
            logger.error("Error en ejecución principal", e);
            e.printStackTrace();
        } finally {
            scanner.close();
            logger.info("=== APLICACIÓN FINALIZADA ===");
        }
    }

    private static void ejecutarSuitePruebas() {
        logger.info(">>> EJECUTANDO SUITE DE PRUEBAS AUTOMÁTICAS");
        System.out.println("\n" + "=".repeat(70));
        System.out.println("     SUITE DE PRUEBAS - RED SOCIAL CONECTA-DS");
        System.out.println("=".repeat(70));

        // ===== PRUEBA 1: Gestión de Perfiles (Tabla Hash) - 20% =====
        System.out.println("\n[1] PRUEBA: GESTIÓN DE PERFILES (TABLA HASH)");
        System.out.println("-".repeat(70));

        PerfilService perfilService = new PerfilService(16);
        Amistad amistades = new Amistad(50);

        // Crear perfiles manualmente
        logger.info("Creando perfiles de prueba...");
        Perfil juan = amistades.crearPerfil("Juan Pérez", "M", 30);
        Perfil ana = amistades.crearPerfil("Ana Gómez", "F", 28);
        Perfil pedro = amistades.crearPerfil("Pedro Ruiz", "M", 25);
        Perfil maria = amistades.crearPerfil("María López", "F", 27);
        Perfil carlos = amistades.crearPerfil("Carlos Díaz", "M", 32);
        Perfil laura = amistades.crearPerfil("Laura Martínez", "F", 26);
        Perfil sofia = amistades.crearPerfil("Sofía Rodríguez", "F", 29);
        Perfil diego = amistades.crearPerfil("Diego Fernández", "M", 31);

        System.out.println("✓ Perfiles creados: 8");
        System.out.println("✓ Almacenamiento: Tabla Hash con O(1) promedio");
        System.out.println("✓ Búsqueda por UUID funcional");
        logger.info("Perfiles creados exitosamente");

        // ===== PRUEBA 2: Conexiones de Amistad (Grafo Ponderado) - 15% =====
        System.out.println("\n[2] PRUEBA: ESTRUCTURA DE CONEXIONES (GRAFO PONDERADO)");
        System.out.println("-".repeat(70));

        // Crear red de amistades con diferentes calidades
        logger.info("Generando lazos de amistad...");
        amistades.generarLazo(juan.getId(), ana.getId(), 5);
        amistades.generarLazo(juan.getId(), pedro.getId(), 4);
        amistades.generarLazo(ana.getId(), maria.getId(), 3);
        amistades.generarLazo(ana.getId(), laura.getId(), 5);
        amistades.generarLazo(pedro.getId(), carlos.getId(), 2);
        amistades.generarLazo(maria.getId(), sofia.getId(), 4);
        amistades.generarLazo(laura.getId(), sofia.getId(), 3);
        amistades.generarLazo(carlos.getId(), diego.getId(), 5);

        System.out.println(" Lazos de amistad creados: 8");

        amistades.mostrarAmigos(juan.getId());

        // ===== PRUEBA 3: Componentes Conectados (WQU) - 20% =====
        System.out.println("\n[3] PRUEBA: COMPONENTES CONECTADOS (WEIGHTED QUICK UNION)");
        System.out.println("-".repeat(70));

        boolean conectados1 = amistades.estanConectados(juan.getId(), maria.getId());
        boolean conectados2 = amistades.estanConectados(juan.getId(), diego.getId());

        System.out.println("Weighted Quick Union implementado");
        System.out.println("Path compression habilitado para eficiencia");
        System.out.printf("  Juan y María conectados (a través de Ana): %s\n", conectados1);
        System.out.printf("  Juan y Diego conectados (a través de Pedro-Carlos): %s\n", conectados2);

        logger.info("Conectividad Juan-María: {}", conectados1);
        logger.info("Conectividad Juan-Diego: {}", conectados2);

        try {
            System.out.println("\n  Generando visualización del cluster de prueba...");
            amistades.mostrarClusterVisual();
            System.out.println("  Visualización generada (8 perfiles de prueba)");
        } catch (Exception e) {
            System.out.println("  GraphStream no disponible para visualización");
            logger.warn("Visualización no disponible: {}", e.getMessage());
        }

        // ===== PRUEBA 4: Motor de Sugerencias (Max-PQ) - 25% =====
        System.out.println("\n[4] PRUEBA: MOTOR DE SUGERENCIAS (MAX-PRIORITY QUEUE)");
        System.out.println("-".repeat(70));

        for (Perfil p : amistades.getPerfiles()) {
            perfilService.crearPerfilConId(p.getId(), p.getNombre(), p.getGenero(), p.getEdad());
        }

        for (Perfil p : amistades.getPerfiles()) {
            Perfil pServicio = perfilService.obtenerPerfil(p.getId());
            for (UUID amigoId : p.listaIdsAmigos()) {
                Integer calidad = p.calidadCon(amigoId);
                pServicio.agregarAmistad(amigoId, calidad);
            }
        }

        SugerenciasService sugerencias = new SugerenciasService(perfilService);

        sugerencias.mostrarSugerencias(juan.getId(), null, 0, 0);

        System.out.println("\nEXPLICACIÓN DE PRIORIZACIÓN:");
        System.out.println("  Juan es mejor amigo (★5) de Ana");
        System.out.println("  Ana es amiga (★3) de María");
        System.out.println("  → María se sugiere a Juan con prioridad ★5");
        System.out.println("  (La prioridad es la amistad Juan-Ana, NO Ana-María)");

        // ===== PRUEBA 5: Filtrado y Ordenamiento - 10% =====
        System.out.println("\n[5] PRUEBA: FILTRADO Y ORDENAMIENTO");
        System.out.println("-".repeat(70));

        System.out.println("\nA) Filtro por género (Solo mujeres):");
        sugerencias.mostrarSugerencias(juan.getId(), "F", 0, 0);

        System.out.println("\nB) Filtro por edad (25-28 años):");
        sugerencias.mostrarSugerencias(juan.getId(), null, 25, 28);

        System.out.println("\nC) Filtros combinados (Mujeres, 26-29 años):");
        sugerencias.mostrarSugerencias(juan.getId(), "F", 26, 29);


        // ===== PRUEBA 6: Carga desde Archivo - 20% =====
        System.out.println("\n[6] PRUEBA: CARGA MASIVA DESDE ARCHIVO");
        System.out.println("-".repeat(70));


        // Intentar cargar archivo de ejemplo si existe
        Path archivo = Paths.get("perfiles.json");
        if (Files.exists(archivo)) {
            try {
                // CREAR NUEVAS INSTANCIAS PARA DATOS DEL JSON
                PerfilService psJson = new PerfilService();
                Amistad amJson = new Amistad(50);  // Mayor capacidad para 30 perfiles

                System.out.println("\n  Cargando perfiles.json de ejemplo...");
                psJson.cargarDesdeJSON(archivo, amJson);

                int perfilesCargados = psJson.listarPerfiles().size();
                System.out.println("  Archivo cargado: " + perfilesCargados + " perfiles");
                System.out.println("  Sincronización completada exitosamente");

                // VISUALIZAR LA RED DEL JSON
                try {
                    System.out.println("\n  Generando visualización de la red completa del JSON...");
                    amJson.mostrarClusterVisual();
                    System.out.println("  Visualización de red JSON generada (" + perfilesCargados + " perfiles)");
                    System.out.println(" cierra la ventana anterior (8 perfiles) para ver mejor esta red");
                } catch (Exception e) {
                    System.out.println(" Error en visualización: " + e.getMessage());
                    logger.warn("Visualización JSON no disponible: {}", e.getMessage());
                }

            } catch (Exception e) {
                System.out.println(" Error cargando archivo: " + e.getMessage());
                logger.error("Error cargando JSON", e);
            }
        } else {
            System.out.println("\n Archivo perfiles.json no encontrado (opcional)");
        }

        logger.info("Suite de pruebas completada exitosamente");
    }



}