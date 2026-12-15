import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class Reportes {
    private final List<Material> materiales;
    private final List<Prestamo> prestamos;

    public Reportes(List<Material> materiales, List<Prestamo> prestamos) {
        this.materiales = materiales;
        this.prestamos = prestamos;
    }

    public List<Material> porTipoYAño(String tipo, int desde, int hasta) {
        return materiales.stream()
                .filter(material -> material.tipo().equalsIgnoreCase(tipo))
                .filter(material -> material.getAño() >= desde && material.getAño() <= hasta)
                .sorted(Comparator.comparing(Material::getTitulo))
                .toList();
    }

    // Nombre exacto exigido por el enunciado; delega en porTipoYAño.
    public List<Material> porTipoYAnio(String tipo, int desde, int hasta) {
        return porTipoYAño(tipo, desde, hasta);
    }

    public List<AutorConteo> topAutores(int n) {
        return materiales.stream()
                .filter(Libro.class::isInstance)
                .map(Libro.class::cast)
                .collect(Collectors.groupingBy(Libro::getAutor, Collectors.counting()))
                .entrySet().stream()
                .sorted(Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue)
                        .reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(Math.max(n, 0))
                .map(entrada -> new AutorConteo(entrada.getKey(), entrada.getValue()))
                .toList();
    }

    public Map<Integer, Double> promedioPaginasPorDecada() {
        return materiales.stream()
                .collect(Collectors.groupingBy(
                        material -> material.getAño() / 10 * 10,
                        TreeMap::new,
                        Collectors.averagingInt(Material::getPaginas)));
    }

    public ResumenDisponibilidad resumenDisponibilidad() {
        long disponibles = materiales.stream()
                .filter(Prestable.class::isInstance)
                .map(Prestable.class::cast)
                .filter(Prestable::estaDisponible)
                .count();
        long prestados = materiales.stream()
                .filter(Prestable.class::isInstance)
                .map(Prestable.class::cast)
                .filter(prestable -> !prestable.estaDisponible())
                .count();
        long noPrestables = materiales.stream()
                .filter(material -> !(material instanceof Prestable))
                .count();
        long totalPrestables = disponibles + prestados;
        double porcentaje = Math.round(prestados * 1000.0 / Math.max(totalPrestables, 1)) / 10.0;
        return new ResumenDisponibilidad(disponibles, prestados, noPrestables, porcentaje);
    }

    public List<Material> buscar(String texto) {
        String patron = Material.normalizar(texto);
        return materiales.stream()
                .filter(material -> material.textoBusqueda().contains(patron))
                .sorted(Comparator.comparing(Material::getTitulo))
                .toList();
    }

    public Optional<Material> masLargo() {
        return materiales.stream()
                .max(Comparator.comparingInt(Material::getPaginas));
    }

    public int totalPaginas() {
        return materiales.stream()
                .mapToInt(Material::getPaginas)
                .sum();
    }

    public List<UsuarioConteo> topUsuarios(int n) {
        return prestamos.stream()
                .collect(Collectors.groupingBy(Prestamo::usuario, Collectors.counting()))
                .entrySet().stream()
                .sorted(Comparator.<Map.Entry<String, Long>>comparingLong(Map.Entry::getValue)
                        .reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(Math.max(n, 0))
                .map(entrada -> new UsuarioConteo(entrada.getKey(), entrada.getValue()))
                .toList();
    }

    public String exportarReporte() {
        return materiales.stream()
                .map(Material::ficha)
                .collect(Collectors.joining(System.lineSeparator()));
    }
}
