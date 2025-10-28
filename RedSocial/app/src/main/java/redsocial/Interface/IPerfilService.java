package redsocial.Interface;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import redsocial.Model.Perfil;

/**
 * Interfaz para el servicio que gestiona perfiles.
 */
public interface IPerfilService {
    Perfil crearPerfil(String nombre, String genero, int edad);
    Perfil crearPerfilConId(UUID id, String nombre, String genero, int edad);
    Perfil obtenerPerfil(UUID id);
    Perfil eliminarPerfil(UUID id);
    List<Perfil> listarPerfiles();
    boolean existePerfil(UUID id);
    void cargarDesdeNDJSON(Path archivo) throws IOException;
}
