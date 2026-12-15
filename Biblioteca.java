import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Biblioteca {
    private final List<Material> materiales;
    private final List<Prestamo> prestamos;

    public Biblioteca() {
        this.materiales = new ArrayList<>();
        this.prestamos = new ArrayList<>();
    }

    public List<Material> getMateriales() {
        return materiales;
    }

    public List<Prestamo> getPrestamos() {
        return prestamos;
    }

    public boolean registrar(Material material) {
        if (buscar(material.getCodigo()).isPresent()) {
            return false;
        }
        materiales.add(material);
        return true;
    }

    public Optional<Material> buscar(String codigo) {
        return materiales.stream()
                .filter(material -> material.getCodigo().equalsIgnoreCase(codigo))
                .findFirst();
    }

    public boolean actualizar(String codigo, String nuevoTitulo, int nuevoAño) {
        Optional<Material> material = buscar(codigo);
        if (material.isEmpty()) {
            return false;
        }
        material.get().setTitulo(nuevoTitulo);
        material.get().setAño(nuevoAño);
        return true;
    }

    public boolean eliminar(String codigo) {
        return materiales.removeIf(material -> material.getCodigo().equalsIgnoreCase(codigo));
    }

    public void registrarPrestamo(Prestamo prestamo) {
        prestamos.add(prestamo);
    }
}
