import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public class Pruebas {
    private static int ejecutadas = 0;
    private static int fallidas = 0;

    public static void main(String[] args) throws Exception {
        Biblioteca biblioteca = Datos.biblioteca();
        Reportes reportes = new Reportes(biblioteca.getMateriales(), biblioteca.getPrestamos());

        ejecutar("porTipoYAño filtra por tipo y rango, y ordena por titulo",
                () -> probarPorTipoYAño(reportes));
        ejecutar("topAutores cuenta, ordena y desempata por autor",
                () -> probarTopAutores(reportes));
        ejecutar("promedioPaginasPorDecada agrupa y promedia",
                () -> probarPromedioPorDecada(reportes));
        ejecutar("resumenDisponibilidad distingue estados",
                () -> probarResumenDisponibilidad(reportes));
        ejecutar("buscar encuentra por titulo y autor sin distinguir mayusculas",
                () -> probarBuscar(reportes));
        ejecutar("masLargo devuelve el material con mas paginas",
                () -> probarMasLargo(reportes));
        ejecutar("totalPaginas suma todas las paginas",
                () -> probarTotalPaginas(reportes));
        ejecutar("topUsuarios cuenta y desempata por usuario",
                () -> probarTopUsuarios(reportes));
        ejecutar("exportarReporte devuelve una linea por material",
                () -> probarExportar(reportes));
        ejecutar("casos vacios devuelven Optional.empty() y listas vacias",
                Pruebas::probarCasosVacios);

        ejecutar("round-trip binario conserva materiales y disponibilidad",
                Pruebas::probarRoundTripBinario);
        ejecutar("round-trip CSV conserva ; y comillas",
                Pruebas::probarRoundTripCsv);
        ejecutar("cargar binario inexistente lanza NoSuchFileException",
                Pruebas::probarBinarioInexistente);
        ejecutar("cargar binario corrupto lanza IOException y no borra el archivo",
                Pruebas::probarBinarioCorrupto);
        ejecutar("servicio carga CSV cuando el binario está corrupto",
                Pruebas::probarServicioFallbackCsv);
        ejecutar("reporte contiene fecha, totales, autores, disponibilidad y catalogo",
                Pruebas::probarReporte);

        System.out.printf("%nPruebas ejecutadas: %d | Correctas: %d | Fallidas: %d%n",
                ejecutadas, ejecutadas - fallidas, fallidas);
        if (fallidas > 0) {
            System.exit(1);
        }
    }

    private static void ejecutar(String nombre, ThrowingRunnable prueba) {
        ejecutadas++;
        try {
            prueba.run();
            System.out.printf("OK    %s%n", nombre);
        } catch (AssertionError | Exception e) {
            fallidas++;
            String mensaje = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            System.out.printf("FALLA %s -> %s%n", nombre, mensaje);
        }
    }

    private static void probarPorTipoYAño(Reportes reportes) {
        List<Material> libros = reportes.porTipoYAño("Libro", 1960, 1989);
        verificar(libros.size() == 7,
                "Se esperaban 7 libros entre 1960 y 1989, se obtuvieron " + libros.size());
        List<String> titulos = libros.stream().map(Material::getTitulo).toList();
        List<String> esperados = List.of(
                "Cien años de soledad",
                "Crónica de una muerte anunciada",
                "El amor en los tiempos del cólera",
                "Eva Luna",
                "La casa de los espíritus",
                "Pedagogía del oprimido",
                "Rayuela");
        verificar(titulos.equals(esperados),
                "Titulos u orden incorrectos. Se obtuvo: " + titulos);

        List<Material> alias = reportes.porTipoYAnio("Libro", 1960, 1989);
        verificar(alias.equals(libros),
                "El alias porTipoYAnio debe devolver el mismo resultado que porTipoYAño");

        List<Material> revistas = reportes.porTipoYAño("revista", 2020, 2024);
        verificar(revistas.size() == 5,
                "Se esperaban 5 revistas entre 2020 y 2024, se obtuvieron " + revistas.size());
    }

    private static void probarTopAutores(Reportes reportes) {
        List<AutorConteo> top = reportes.topAutores(3);
        verificar(top.size() == 3, "Se esperaban 3 autores, se obtuvieron " + top.size());
        verificar(top.get(0).equals(new AutorConteo("Gabriel García Márquez", 3)),
                "Primer autor incorrecto: " + top.get(0));
        verificar(top.get(1).equals(new AutorConteo("Isabel Allende", 2)),
                "Segundo autor incorrecto: " + top.get(1));
        verificar(top.get(2).equals(new AutorConteo("Jorge Luis Borges", 2)),
                "Tercer autor incorrecto: " + top.get(2));
    }

    private static void probarPromedioPorDecada(Reportes reportes) {
        Map<Integer, Double> promedios = reportes.promedioPaginasPorDecada();
        verificar(promedios.size() == 5,
                "Se esperaban 5 decadas, se obtuvieron " + promedios.size());
        verificar(cerca(promedios.get(1940), 160.0), "1940 incorrecto: " + promedios.get(1940));
        verificar(cerca(promedios.get(1950), 320.0), "1950 incorrecto: " + promedios.get(1950));
        verificar(cerca(promedios.get(1960), 437.0), "1960 incorrecto: " + promedios.get(1960));
        verificar(cerca(promedios.get(1980), 320.25), "1980 incorrecto: " + promedios.get(1980));
        verificar(cerca(promedios.get(2020), 92.0), "2020 incorrecto: " + promedios.get(2020));
        verificar(promedios.keySet().stream().toList().equals(List.of(1940, 1950, 1960, 1980, 2020)),
                "Las claves no estan ordenadas: " + promedios.keySet());
    }

    private static void probarResumenDisponibilidad(Reportes reportes) {
        ResumenDisponibilidad resumen = reportes.resumenDisponibilidad();
        verificar(resumen.disponibles() == 7,
                "Se esperaban 7 disponibles, se obtuvieron " + resumen.disponibles());
        verificar(resumen.prestados() == 3,
                "Se esperaban 3 prestados, se obtuvieron " + resumen.prestados());
        verificar(resumen.noPrestables() == 5,
                "Se esperaban 5 no prestables, se obtuvieron " + resumen.noPrestables());
        verificar(cerca(resumen.porcentajePrestados(), 30.0),
                "Se esperaba 30.0%, se obtuvo " + resumen.porcentajePrestados());
    }

    private static void probarBuscar(Reportes reportes) {
        List<Material> garcia = reportes.buscar("garcía");
        verificar(garcia.size() == 3,
                "Se esperaban 3 coincidencias para 'garcía', se obtuvieron " + garcia.size());
        List<String> titulos = garcia.stream().map(Material::getTitulo).toList();
        verificar(titulos.equals(List.of(
                "Cien años de soledad",
                "Crónica de una muerte anunciada",
                "El amor en los tiempos del cólera")),
                "Titulos u orden incorrectos: " + titulos);

        List<Material> borges = reportes.buscar("borges");
        verificar(borges.size() == 2,
                "Se esperaban 2 coincidencias para 'borges', se obtuvieron " + borges.size());

        List<Material> sinTilde = reportes.buscar("garcia");
        verificar(sinTilde.size() == 3,
                "Se esperaban 3 coincidencias para 'garcia' (sin tilde), se obtuvieron " + sinTilde.size());

        List<Material> mayusculas = reportes.buscar("GARCÍA");
        verificar(mayusculas.size() == 3,
                "Se esperaban 3 coincidencias para 'GARCÍA', se obtuvieron " + mayusculas.size());
    }

    private static void probarMasLargo(Reportes reportes) {
        Optional<Material> masLargo = reportes.masLargo();
        verificar(masLargo.isPresent(), "masLargo no deberia estar vacio con el dataset");
        verificar(masLargo.get().getTitulo().equals("Rayuela"),
                "Se esperaba Rayuela, se obtuvo " + masLargo.get().getTitulo());
        verificar(masLargo.get().getPaginas() == 600,
                "Se esperaban 600 paginas, se obtuvieron " + masLargo.get().getPaginas());
    }

    private static void probarTotalPaginas(Reportes reportes) {
        verificar(reportes.totalPaginas() == 3692,
                "Se esperaban 3692 paginas, se obtuvieron " + reportes.totalPaginas());
    }

    private static void probarTopUsuarios(Reportes reportes) {
        List<UsuarioConteo> top = reportes.topUsuarios(2);
        verificar(top.size() == 2, "Se esperaban 2 usuarios, se obtuvieron " + top.size());
        verificar(top.get(0).equals(new UsuarioConteo("Luis", 3)),
                "Primer usuario incorrecto: " + top.get(0));
        verificar(top.get(1).equals(new UsuarioConteo("Marta", 3)),
                "Segundo usuario incorrecto: " + top.get(1));
    }

    private static void probarExportar(Reportes reportes) {
        String exportado = reportes.exportarReporte();
        verificar(exportado.lines().count() == 15,
                "Se esperaban 15 lineas, se obtuvieron " + exportado.lines().count());
        verificar(exportado.contains("LIB-001") && exportado.contains("REV-005"),
                "El catalogo exportado no contiene los codigos esperados");
    }

    private static void probarCasosVacios() {
        Reportes vacio = new Reportes(List.of(), List.of());
        verificar(vacio.masLargo().isEmpty(), "masLargo debe devolver Optional.empty() sin materiales");
        verificar(vacio.buscar("cualquiera").isEmpty(), "buscar debe devolver una lista vacia sin coincidencias");
        verificar(vacio.porTipoYAño("Libro", 1900, 2100).isEmpty(),
                "porTipoYAño debe devolver una lista vacia sin materiales");
        verificar(vacio.totalPaginas() == 0, "totalPaginas debe ser 0 sin materiales");
    }

    private static void probarRoundTripBinario() throws Exception {
        Path dir = Files.createTempDirectory("prueba-bin");
        try {
            Path ruta = dir.resolve("biblioteca.bin");
            RepositorioBinario repo = new RepositorioBinario(ruta);
            List<Material> originales = Datos.biblioteca().getMateriales();

            repo.guardar(originales);
            List<Material> cargados = repo.cargar();

            verificar(cargados.size() == originales.size(),
                    "Se esperaban " + originales.size() + " materiales, se obtuvieron " + cargados.size());
            verificar(mismoContenido(originales, cargados),
                    "El round-trip binario no conservó el contenido");
            verificar(estadoLibro(cargados, "LIB-001") == false,
                    "LIB-001 debe estar prestado tras el round-trip binario");
            verificar(estadoLibro(cargados, "LIB-002") == true,
                    "LIB-002 debe estar disponible tras el round-trip binario");
        } finally {
            borrarDirectorio(dir);
        }
    }

    private static void probarRoundTripCsv() throws Exception {
        Path dir = Files.createTempDirectory("prueba-csv");
        try {
            Path ruta = dir.resolve("biblioteca.csv");
            RepositorioCsv repo = new RepositorioCsv(ruta);
            List<Material> originales = List.of(
                    new Libro("LIB-001", "Cien años; edición \"especial\"", 1967, 471, "Gabriel García Márquez"),
                    new Revista("REV-001", "Revista; \"Semana\"", 2024, 80, 1500, "Semanal"));

            repo.guardar(originales);
            List<Material> cargados = repo.cargar();

            verificar(cargados.size() == 2, "Se esperaban 2 materiales, se obtuvieron " + cargados.size());
            Material libro = cargados.get(0);
            verificar(libro instanceof Libro, "El primer material debe ser Libro");
            verificar(libro.getTitulo().equals("Cien años; edición \"especial\""),
                    "El título con ; y comillas no se conservó: " + libro.getTitulo());
            verificar(((Libro) libro).getAutor().equals("Gabriel García Márquez"),
                    "El autor no se conservó");
            Material revista = cargados.get(1);
            verificar(revista.getTitulo().equals("Revista; \"Semana\""),
                    "El título de revista con ; y comillas no se conservó: " + revista.getTitulo());
            verificar(((Revista) revista).getNumero() == 1500, "El número de revista no se conservó");
        } finally {
            borrarDirectorio(dir);
        }
    }

    private static void probarBinarioInexistente() throws Exception {
        Path dir = Files.createTempDirectory("prueba-inexistente");
        try {
            Path ruta = dir.resolve("no-existe.bin");
            RepositorioBinario repo = new RepositorioBinario(ruta);
            boolean lanzo = false;
            try {
                repo.cargar();
            } catch (IOException e) {
                lanzo = true;
            }
            verificar(lanzo, "Cargar un binario inexistente debe lanzar IOException");
        } finally {
            borrarDirectorio(dir);
        }
    }

    private static void probarBinarioCorrupto() throws Exception {
        Path dir = Files.createTempDirectory("prueba-corrupto");
        try {
            Path ruta = dir.resolve("biblioteca.bin");
            Files.write(ruta, new byte[] {1, 2, 3, 4, 5});
            RepositorioBinario repo = new RepositorioBinario(ruta);

            boolean lanzo = false;
            try {
                repo.cargar();
            } catch (IOException e) {
                lanzo = e.getMessage() != null && !e.getMessage().isBlank();
            }
            verificar(lanzo, "Cargar un binario corrupto debe lanzar IOException con mensaje");
            verificar(Files.exists(ruta), "El archivo corrupto no debe borrarse automáticamente");
        } finally {
            borrarDirectorio(dir);
        }
    }

    private static void probarServicioFallbackCsv() throws Exception {
        Path dir = Files.createTempDirectory("prueba-servicio");
        try {
            Path bin = dir.resolve("biblioteca.bin");
            Path csv = dir.resolve("biblioteca.csv");
            Path reporte = dir.resolve("reporte.txt");
            Files.write(bin, new byte[] {9, 9, 9});
            Files.copy(Path.of("datos", "biblioteca.csv"), csv);

            BibliotecaService service = new BibliotecaService(
                    new RepositorioBinario(bin),
                    new RepositorioCsv(csv),
                    reporte);
            service.cargarInicial();

            verificar(service.getBiblioteca().getMateriales().size() == 15,
                    "El servicio debía cargar 15 materiales desde el CSV, obtuvo "
                            + service.getBiblioteca().getMateriales().size());
            verificar("csv".equals(service.getOrigenCarga()),
                    "El origen de carga debía ser csv, fue: " + service.getOrigenCarga());
            verificar(Files.exists(bin), "El servicio no debe borrar el binario corrupto");
        } finally {
            borrarDirectorio(dir);
        }
    }

    private static void probarReporte() throws Exception {
        Path dir = Files.createTempDirectory("prueba-reporte");
        try {
            Path bin = dir.resolve("biblioteca.bin");
            Path csv = dir.resolve("biblioteca.csv");
            Path reporte = dir.resolve("reporte.txt");
            Files.copy(Path.of("datos", "biblioteca.csv"), csv);

            BibliotecaService service = new BibliotecaService(
                    new RepositorioBinario(bin),
                    new RepositorioCsv(csv),
                    reporte);
            service.cargarInicial();
            service.generarReporte();

            verificar(Files.exists(reporte), "No se generó el archivo de reporte");
            String contenido = Files.readString(reporte, StandardCharsets.UTF_8);
            verificar(contenido.contains("REPORTE DE LA BIBLIOTECA"), "Falta el título del reporte");
            verificar(contenido.contains("Fecha y hora:"), "Falta la fecha y hora");
            verificar(contenido.contains("Total de materiales: 15"), "Falta o es incorrecto el total de materiales");
            verificar(contenido.contains("Total de páginas: 3692"), "Falta o es incorrecto el total de páginas");
            verificar(contenido.contains("Gabriel García Márquez - 3"), "Falta el top de autores");
            verificar(contenido.contains("Disponibles: 7"), "Falta disponibles");
            verificar(contenido.contains("Prestados: 3"), "Falta prestados");
            verificar(contenido.contains("No prestables: 5"), "Falta no prestables");
            verificar(contenido.contains("Codigo;Titulo;Tipo"), "Falta el encabezado del catálogo");
            verificar(contenido.contains("LIB-001;Cien años de soledad;Libro"), "Falta un material en el catálogo");
        } finally {
            borrarDirectorio(dir);
        }
    }

    private static boolean mismoContenido(List<Material> originales, List<Material> cargados) {
        if (originales.size() != cargados.size()) {
            return false;
        }
        for (int i = 0; i < originales.size(); i++) {
            Material a = originales.get(i);
            Material b = cargados.get(i);
            if (!a.getCodigo().equals(b.getCodigo())
                    || !a.getTitulo().equals(b.getTitulo())
                    || a.getAño() != b.getAño()
                    || a.getPaginas() != b.getPaginas()
                    || !a.tipo().equals(b.tipo())) {
                return false;
            }
            if (a instanceof Libro la && b instanceof Libro lb) {
                if (!la.getAutor().equals(lb.getAutor()) || la.estaDisponible() != lb.estaDisponible()) {
                    return false;
                }
            }
            if (a instanceof Revista ra && b instanceof Revista rb) {
                if (ra.getNumero() != rb.getNumero() || !ra.getPeriodicidad().equals(rb.getPeriodicidad())) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean estadoLibro(List<Material> materiales, String codigo) {
        return materiales.stream()
                .filter(material -> material.getCodigo().equals(codigo))
                .filter(Libro.class::isInstance)
                .map(Libro.class::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontró el libro " + codigo))
                .estaDisponible();
    }

    private static void borrarDirectorio(Path dir) throws IOException {
        if (Files.notExists(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }

    private static boolean cerca(double valor, double esperado) {
        return Math.abs(valor - esperado) < 0.0001;
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
