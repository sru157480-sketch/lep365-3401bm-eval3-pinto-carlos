import java.io.IOException;
import java.util.List;

public interface Repositorio {
    List<Material> cargar() throws IOException;

    void guardar(List<Material> materiales) throws IOException;
}
