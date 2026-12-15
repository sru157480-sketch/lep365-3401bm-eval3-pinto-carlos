import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.StreamCorruptedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class RepositorioBinario implements Repositorio {
    private final Path ruta;

    public RepositorioBinario(Path ruta) {
        this.ruta = ruta;
    }

    public Path getRuta() {
        return ruta;
    }

    @Override
    public List<Material> cargar() throws IOException {
        if (Files.notExists(ruta)) {
            throw new NoSuchFileException(ruta.toString());
        }
        if (Files.size(ruta) == 0) {
            throw new IOException("El archivo binario está vacío: " + ruta.getFileName());
        }

        try (InputStream in = Files.newInputStream(ruta);
                BufferedInputStream bin = new BufferedInputStream(in);
                ObjectInputStream ois = new ObjectInputStream(bin)) {

            Object objeto = ois.readObject();
            if (!(objeto instanceof List<?> lista)) {
                throw new IOException("El archivo binario no contiene una lista de materiales.");
            }

            List<Material> materiales = new ArrayList<>();
            for (Object item : lista) {
                if (!(item instanceof Material material)) {
                    throw new IOException("El archivo binario contiene un dato que no es Material.");
                }
                materiales.add(material);
            }
            return materiales;

        } catch (EOFException e) {
            throw new IOException("El archivo binario está incompleto o truncado: " + ruta.getFileName(), e);
        } catch (StreamCorruptedException e) {
            throw new IOException("El archivo binario está corrupto: " + ruta.getFileName(), e);
        } catch (InvalidClassException e) {
            throw new IOException("La versión de los datos no es compatible con esta versión del programa: "
                    + ruta.getFileName(), e);
        } catch (ClassNotFoundException e) {
            throw new IOException("El archivo binario contiene una clase desconocida: " + e.getMessage(), e);
        }
    }

    @Override
    public void guardar(List<Material> materiales) throws IOException {
        Path padre = ruta.toAbsolutePath().getParent();
        if (padre != null) {
            Files.createDirectories(padre);
        }

        Path temporal = Files.createTempFile(padre != null ? padre : Path.of("."),
                "biblioteca-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(temporal);
                    BufferedOutputStream bout = new BufferedOutputStream(out);
                    ObjectOutputStream oos = new ObjectOutputStream(bout)) {
                oos.writeObject(new ArrayList<>(materiales));
            }

            try {
                Files.move(temporal, ruta, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, ruta, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException ignored) {
                // se conserva el error original
            }
            throw e;
        }
    }
}
