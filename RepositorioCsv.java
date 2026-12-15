import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class RepositorioCsv implements Repositorio {
    private static final String ENCABEZADO = "codigo;tipo;titulo;anio;paginas;autor;numero;periodicidad;disponible";
    private static final int TOTAL_CAMPOS = 9;

    private final Path ruta;

    public RepositorioCsv(Path ruta) {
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

        String contenido;
        try (BufferedReader reader = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            StringBuilder sb = new StringBuilder();
            char[] buffer = new char[4096];
            int leidos;
            while ((leidos = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, leidos);
            }
            contenido = sb.toString();
        }

        if (contenido.isEmpty()) {
            throw new IOException("El archivo CSV está vacío: " + ruta.getFileName());
        }

        List<String> lineas = parsearLineas(contenido);
        if (lineas.isEmpty()) {
            throw new IOException("El archivo CSV está vacío: " + ruta.getFileName());
        }

        String primera = limpiarBom(lineas.get(0)).trim();
        if (!primera.equalsIgnoreCase(ENCABEZADO)) {
            throw new IOException("El encabezado del CSV no es válido. Se esperaba: " + ENCABEZADO);
        }

        List<Material> materiales = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            String linea = lineas.get(i);
            if (linea.trim().isEmpty()) {
                continue;
            }
            List<String> campos = parsearCampos(linea);
            if (campos.size() != TOTAL_CAMPOS) {
                throw new IOException("La línea " + (i + 1) + " del CSV tiene " + campos.size()
                        + " campos; se esperaban " + TOTAL_CAMPOS + ".");
            }
            materiales.add(construirMaterial(campos, i + 1));
        }
        return materiales;
    }

    @Override
    public void guardar(List<Material> materiales) throws IOException {
        Path padre = ruta.toAbsolutePath().getParent();
        if (padre != null) {
            Files.createDirectories(padre);
        }

        Path temporal = Files.createTempFile(padre != null ? padre : Path.of("."),
                "biblioteca-", ".csv.tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                writer.write(ENCABEZADO);
                writer.newLine();
                for (Material material : materiales) {
                    writer.write(serializar(material));
                    writer.newLine();
                }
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

    private Material construirMaterial(List<String> campos, int numeroLinea) throws IOException {
        String codigo = campos.get(0).trim();
        String tipo = campos.get(1).trim();
        String titulo = campos.get(2);
        String anioTexto = campos.get(3).trim();
        String paginasTexto = campos.get(4).trim();
        String autor = campos.get(5);
        String numeroTexto = campos.get(6).trim();
        String periodicidad = campos.get(7);
        String disponibleTexto = campos.get(8).trim();

        if (codigo.isEmpty() || tipo.isEmpty() || titulo.trim().isEmpty()) {
            throw new IOException("La línea " + numeroLinea + " del CSV tiene campos obligatorios vacíos.");
        }

        int anio = parsearEntero(anioTexto, "anio", numeroLinea);
        int paginas = parsearEntero(paginasTexto, "paginas", numeroLinea);

        if ("Libro".equalsIgnoreCase(tipo)) {
            if (autor.trim().isEmpty()) {
                throw new IOException("La línea " + numeroLinea + " del CSV: un libro debe tener autor.");
            }
            Libro libro = new Libro(codigo, titulo, anio, paginas, autor);
            if ("false".equalsIgnoreCase(disponibleTexto)) {
                libro.prestar();
            } else if (!"true".equalsIgnoreCase(disponibleTexto) && !disponibleTexto.isEmpty()) {
                throw new IOException("La línea " + numeroLinea + " del CSV: disponible debe ser true o false.");
            }
            return libro;
        }

        if ("Revista".equalsIgnoreCase(tipo)) {
            int numero = parsearEntero(numeroTexto, "numero", numeroLinea);
            if (periodicidad.trim().isEmpty()) {
                throw new IOException("La línea " + numeroLinea + " del CSV: una revista debe tener periodicidad.");
            }
            return new Revista(codigo, titulo, anio, paginas, numero, periodicidad);
        }

        throw new IOException("La línea " + numeroLinea + " del CSV tiene un tipo no válido: " + tipo);
    }

    private int parsearEntero(String valor, String campo, int numeroLinea) throws IOException {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IOException("La línea " + numeroLinea + " del CSV tiene un valor inválido para " + campo
                    + ": " + valor, e);
        }
    }

    private String serializar(Material material) {
        String autor = "";
        String numero = "";
        String periodicidad = "";
        String disponible = "";

        if (material instanceof Libro libro) {
            autor = libro.getAutor();
            disponible = String.valueOf(libro.estaDisponible());
        } else if (material instanceof Revista revista) {
            numero = String.valueOf(revista.getNumero());
            periodicidad = revista.getPeriodicidad();
        }

        return String.join(";",
                escapar(material.getCodigo()),
                escapar(material.tipo()),
                escapar(material.getTitulo()),
                escapar(String.valueOf(material.getAño())),
                escapar(String.valueOf(material.getPaginas())),
                escapar(autor),
                escapar(numero),
                escapar(periodicidad),
                escapar(disponible));
    }

    private String escapar(String valor) {
        String texto = valor == null ? "" : valor;
        boolean necesitaComillas = texto.contains(";") || texto.contains("\"")
                || texto.contains("\n") || texto.contains("\r");
        if (!necesitaComillas) {
            return texto;
        }
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }

    private List<String> parsearLineas(String contenido) {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;

        for (int i = 0; i < contenido.length(); i++) {
            char c = contenido.charAt(i);
            if (c == '"') {
                if (enComillas && i + 1 < contenido.length() && contenido.charAt(i + 1) == '"') {
                    actual.append('"').append('"');
                    i++;
                } else {
                    enComillas = !enComillas;
                    actual.append(c);
                }
            } else if ((c == '\n' || c == '\r') && !enComillas) {
                lineas.add(actual.toString());
                actual.setLength(0);
                if (c == '\r' && i + 1 < contenido.length() && contenido.charAt(i + 1) == '\n') {
                    i++;
                }
            } else {
                actual.append(c);
            }
        }

        if (actual.length() > 0 || (!contenido.isEmpty() && (contenido.endsWith("\n") || contenido.endsWith("\r")))) {
            lineas.add(actual.toString());
        }
        return lineas;
    }

    private List<String> parsearCampos(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (c == '"') {
                if (enComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else {
                    enComillas = !enComillas;
                }
            } else if (c == ';' && !enComillas) {
                campos.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        campos.add(actual.toString());
        return campos;
    }

    private String limpiarBom(String texto) {
        if (texto != null && !texto.isEmpty() && texto.charAt(0) == '\uFEFF') {
            return texto.substring(1);
        }
        return texto;
    }
}
