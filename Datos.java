import java.time.LocalDate;

public final class Datos {
    private Datos() {
    }

    public static Biblioteca biblioteca() {
        Biblioteca biblioteca = new Biblioteca();
        cargarMateriales(biblioteca);
        cargarPrestamos(biblioteca);
        return biblioteca;
    }

    private static void cargarMateriales(Biblioteca biblioteca) {
        libro(biblioteca, "LIB-001", "Cien años de soledad", 1967, 471, "Gabriel García Márquez", true);
        libro(biblioteca, "LIB-002", "El amor en los tiempos del cólera", 1985, 368, "Gabriel García Márquez", false);
        libro(biblioteca, "LIB-003", "Crónica de una muerte anunciada", 1981, 120, "Gabriel García Márquez", true);
        libro(biblioteca, "LIB-004", "La casa de los espíritus", 1982, 433, "Isabel Allende", false);
        libro(biblioteca, "LIB-005", "Eva Luna", 1987, 360, "Isabel Allende", false);
        libro(biblioteca, "LIB-006", "Rayuela", 1963, 600, "Julio Cortázar", true);
        libro(biblioteca, "LIB-007", "Ficciones", 1944, 174, "Jorge Luis Borges", false);
        libro(biblioteca, "LIB-008", "El Aleph", 1949, 146, "Jorge Luis Borges", false);
        libro(biblioteca, "LIB-009", "Pedagogía del oprimido", 1968, 240, "Paulo Freire", false);
        libro(biblioteca, "LIB-010", "Los ríos profundos", 1958, 320, "José María Arguedas", false);

        revista(biblioteca, "REV-001", "Revista Semana", 2024, 80, 1500, "Semanal");
        revista(biblioteca, "REV-002", "National Geographic", 2023, 120, 45, "Mensual");
        revista(biblioteca, "REV-003", "Muy Interesante", 2022, 100, 388, "Mensual");
        revista(biblioteca, "REV-004", "Revista Credencial", 2021, 90, 300, "Mensual");
        revista(biblioteca, "REV-005", "Ciencia Hoy", 2020, 70, 12, "Bimestral");
    }

    private static void libro(Biblioteca biblioteca, String codigo, String titulo, int año, int paginas,
            String autor, boolean prestado) {
        Libro libro = new Libro(codigo, titulo, año, paginas, autor);
        if (prestado) {
            libro.prestar();
        }
        biblioteca.registrar(libro);
    }

    private static void revista(Biblioteca biblioteca, String codigo, String titulo, int año, int paginas,
            int numero, String periodicidad) {
        biblioteca.registrar(new Revista(codigo, titulo, año, paginas, numero, periodicidad));
    }

    private static void cargarPrestamos(Biblioteca biblioteca) {
        biblioteca.registrarPrestamo(new Prestamo(1001, "Ana", "LIB-001", LocalDate.of(2026, 11, 20)));
        biblioteca.registrarPrestamo(new Prestamo(1001, "Ana", "LIB-004", LocalDate.of(2026, 11, 25)));
        biblioteca.registrarPrestamo(new Prestamo(1002, "Luis", "LIB-002", LocalDate.of(2026, 11, 18)));
        biblioteca.registrarPrestamo(new Prestamo(1002, "Luis", "LIB-006", LocalDate.of(2026, 11, 22)));
        biblioteca.registrarPrestamo(new Prestamo(1002, "Luis", "LIB-009", LocalDate.of(2026, 11, 29)));
        biblioteca.registrarPrestamo(new Prestamo(1003, "Marta", "LIB-003", LocalDate.of(2026, 11, 19)));
        biblioteca.registrarPrestamo(new Prestamo(1003, "Marta", "LIB-007", LocalDate.of(2026, 11, 24)));
        biblioteca.registrarPrestamo(new Prestamo(1003, "Marta", "LIB-008", LocalDate.of(2026, 11, 28)));
        biblioteca.registrarPrestamo(new Prestamo(1004, "Pedro", "LIB-005", LocalDate.of(2026, 11, 26)));
    }
}
