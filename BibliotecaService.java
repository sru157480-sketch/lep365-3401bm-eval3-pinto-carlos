import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class BibliotecaService {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Repositorio binario;
    private final Repositorio csv;
    private final Path rutaReporte;
    private Biblioteca biblioteca;
    private String origenCarga;

    public BibliotecaService(Repositorio binario, Repositorio csv, Path rutaReporte) {
        this.binario = binario;
        this.csv = csv;
        this.rutaReporte = rutaReporte;
        this.biblioteca = new Biblioteca();
        this.origenCarga = "sin cargar";
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public String getOrigenCarga() {
        return origenCarga;
    }

    public void cargarInicial() {
        try {
            biblioteca = cargarDesde(binario);
            origenCarga = "binario";
            System.out.println("Datos cargados desde el archivo binario.");
            return;
        } catch (IOException e) {
            System.out.println("No se pudo cargar el binario: " + e.getMessage());
            System.out.println("Se intentará cargar el CSV inicial.");
        }

        try {
            biblioteca = cargarDesde(csv);
            origenCarga = "csv";
            System.out.println("Datos cargados desde el archivo CSV.");
        } catch (IOException e) {
            biblioteca = new Biblioteca();
            origenCarga = "vacio";
            System.out.println("No se pudo cargar el CSV: " + e.getMessage());
            System.out.println("Se iniciará con una biblioteca vacía.");
        }
    }

    public void guardar() throws IOException {
        binario.guardar(biblioteca.getMateriales());
        origenCarga = "binario";
    }

    public void exportarCsv() throws IOException {
        csv.guardar(biblioteca.getMateriales());
    }

    public void generarReporte() throws IOException {
        Path padre = rutaReporte.toAbsolutePath().getParent();
        if (padre != null) {
            Files.createDirectories(padre);
        }

        Path temporal = Files.createTempFile(padre != null ? padre : Path.of("."),
                "reporte-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                escribirReporte(writer);
            }

            try {
                Files.move(temporal, rutaReporte, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, rutaReporte, StandardCopyOption.REPLACE_EXISTING);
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

    private Biblioteca cargarDesde(Repositorio repositorio) throws IOException {
        List<Material> materiales = repositorio.cargar();
        Biblioteca cargada = new Biblioteca();
        for (Material material : materiales) {
            boolean registrado = cargada.registrar(material);
            if (!registrado) {
                throw new IOException("El archivo contiene un código duplicado: " + material.getCodigo());
            }
        }
        return cargada;
    }

    private void escribirReporte(BufferedWriter writer) throws IOException {
        Reportes reportes = new Reportes(biblioteca.getMateriales(), biblioteca.getPrestamos());
        ResumenDisponibilidad resumen = reportes.resumenDisponibilidad();
        List<AutorConteo> autores = reportes.topAutores(5);

        writer.write("REPORTE DE LA BIBLIOTECA");
        writer.newLine();
        writer.write("Fecha y hora: " + LocalDateTime.now().format(FORMATO_FECHA));
        writer.newLine();
        writer.write("Origen de carga: " + origenCarga);
        writer.newLine();
        writer.newLine();

        writer.write("RESUMEN");
        writer.newLine();
        writer.write("Total de materiales: " + biblioteca.getMateriales().size());
        writer.newLine();
        writer.write("Total de páginas: " + reportes.totalPaginas());
        writer.newLine();
        writer.newLine();

        writer.write("TOP DE AUTORES");
        writer.newLine();
        if (autores.isEmpty()) {
            writer.write("No hay autores registrados.");
            writer.newLine();
        } else {
            for (int i = 0; i < autores.size(); i++) {
                AutorConteo autor = autores.get(i);
                writer.write((i + 1) + ". " + autor.autor() + " - " + autor.cantidad());
                writer.newLine();
            }
        }
        writer.newLine();

        writer.write("DISPONIBILIDAD");
        writer.newLine();
        writer.write("Disponibles: " + resumen.disponibles());
        writer.newLine();
        writer.write("Prestados: " + resumen.prestados());
        writer.newLine();
        writer.write("No prestables: " + resumen.noPrestables());
        writer.newLine();
        writer.write("Porcentaje prestados: " + String.format(java.util.Locale.US, "%.1f", resumen.porcentajePrestados()) + "%");
        writer.newLine();
        writer.newLine();

        writer.write("CATALOGO");
        writer.newLine();
        writer.write("Codigo;Titulo;Tipo");
        writer.newLine();
        for (Material material : biblioteca.getMateriales()) {
            writer.write(material.getCodigo() + ";" + material.getTitulo() + ";" + material.tipo());
            writer.newLine();
        }
    }
}
