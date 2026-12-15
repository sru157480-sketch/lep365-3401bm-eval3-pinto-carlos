import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final Path RUTA_BIN = Path.of("datos", "biblioteca.bin");
    private static final Path RUTA_CSV = Path.of("datos", "biblioteca.csv");
    private static final Path RUTA_REPORTE = Path.of("datos", "reporte.txt");
    private static final BibliotecaService SERVICE = new BibliotecaService(
            new RepositorioBinario(RUTA_BIN),
            new RepositorioCsv(RUTA_CSV),
            RUTA_REPORTE);

    public static void main(String[] args) {
        SERVICE.cargarInicial();
        System.out.printf("Materiales cargados: %d.%n", biblioteca().getMateriales().size());

        int opcion;
        do {
            mostrarMenu();
            opcion = leerEntero("Seleccione una opcion: ");
            procesarOpcion(opcion);
        } while (opcion != 0);

        System.out.println("Gracias por usar Biblioteca LEP365. ¡Hasta luego!");
        SCANNER.close();
    }

    private static Biblioteca biblioteca() {
        return SERVICE.getBiblioteca();
    }

    private static Reportes reportes() {
        return new Reportes(biblioteca().getMateriales(), biblioteca().getPrestamos());
    }

    private static void mostrarMenu() {
        System.out.println();
        System.out.println("==== BIBLIOTECA LEP365 | UNIDAD 3 ====");
        System.out.println("1. Registrar material");
        System.out.println("2. Listar materiales");
        System.out.println("3. Buscar por código");
        System.out.println("4. Actualizar material");
        System.out.println("5. Eliminar material");
        System.out.println("6. Prestar material");
        System.out.println("7. Devolver material");
        System.out.println("8. Reportes");
        System.out.println("9. Guardar");
        System.out.println("10. Exportar CSV");
        System.out.println("11. Generar reporte");
        System.out.println("0. Salir");
    }

    private static void procesarOpcion(int opcion) {
        switch (opcion) {
            case 1:
                registrarMaterial();
                break;
            case 2:
                listarMateriales();
                break;
            case 3:
                buscarMaterial();
                break;
            case 4:
                actualizarMaterial();
                break;
            case 5:
                eliminarMaterial();
                break;
            case 6:
                prestarMaterial();
                break;
            case 7:
                devolverMaterial();
                break;
            case 8:
                menuReportes();
                break;
            case 9:
                guardarDatos();
                break;
            case 10:
                exportarCsv();
                break;
            case 11:
                generarReporte();
                break;
            case 0:
                // Salir: el mensaje se muestra en main.
                break;
            default:
                System.out.println("Opcion invalida. Intente de nuevo.");
                break;
        }
    }

    private static void registrarMaterial() {
        System.out.println("Tipo de material a registrar:");
        System.out.println("1. Libro");
        System.out.println("2. Revista");
        int tipo = leerEntero("Seleccione el tipo: ");

        if (tipo != 1 && tipo != 2) {
            System.out.println("Tipo invalido. Debe seleccionar 1 (Libro) o 2 (Revista).");
            return;
        }

        String codigo = leerTextoNoVacio("Codigo: ");
        if (biblioteca().buscar(codigo).isPresent()) {
            System.out.println("Ya existe un material con ese codigo. No se puede duplicar.");
            return;
        }

        String titulo = leerTextoNoVacio("Titulo: ");
        int año = leerEnteroPositivo("Año: ");
        int paginas = leerEnteroPositivo("Paginas: ");

        Material material;
        if (tipo == 1) {
            String autor = leerTextoNoVacio("Autor: ");
            material = new Libro(codigo, titulo, año, paginas, autor);
        } else {
            int numero = leerEnteroPositivo("Numero de la revista: ");
            String periodicidad = leerTextoNoVacio("Periodicidad (ej. Mensual): ");
            material = new Revista(codigo, titulo, año, paginas, numero, periodicidad);
        }

        boolean registrado = biblioteca().registrar(material);
        if (registrado) {
            System.out.printf("Material registrado correctamente. Total registrados: %d%n",
                    biblioteca().getMateriales().size());
        } else {
            System.out.println("No se pudo registrar el material.");
        }
    }

    private static void listarMateriales() {
        System.out.println();
        System.out.println("---- LISTADO DE MATERIALES ----");
        List<Material> materiales = biblioteca().getMateriales();
        if (materiales.isEmpty()) {
            System.out.println("No hay materiales registrados.");
            return;
        }
        System.out.printf("Total de materiales: %d%n", materiales.size());
        System.out.println("----------------------------------------");
        for (int i = 0; i < materiales.size(); i++) {
            System.out.printf("%d. %s%n", (i + 1), materiales.get(i).ficha());
        }
    }

    private static void buscarMaterial() {
        String codigo = leerTextoNoVacio("Ingrese el codigo a buscar: ");
        Optional<Material> material = biblioteca().buscar(codigo);
        if (material.isEmpty()) {
            System.out.println("No se encontro ningun material con ese codigo.");
            return;
        }
        System.out.println("Material encontrado:");
        System.out.println(material.get().ficha());
    }

    private static void actualizarMaterial() {
        String codigo = leerTextoNoVacio("Ingrese el codigo del material a actualizar: ");
        Optional<Material> material = biblioteca().buscar(codigo);
        if (material.isEmpty()) {
            System.out.println("No se encontro ningun material con ese codigo.");
            return;
        }

        System.out.println("Material actual:");
        System.out.println(material.get().ficha());

        String nuevoTitulo = leerTextoNoVacio("Nuevo titulo: ");
        int nuevoAño = leerEnteroPositivo("Nuevo año: ");

        boolean actualizado = biblioteca().actualizar(codigo, nuevoTitulo, nuevoAño);
        if (actualizado) {
            System.out.println("Material actualizado correctamente.");
            System.out.println(biblioteca().buscar(codigo).get().ficha());
        } else {
            System.out.println("No se pudo actualizar el material.");
        }
    }

    private static void eliminarMaterial() {
        String codigo = leerTextoNoVacio("Ingrese el codigo del material a eliminar: ");
        Optional<Material> material = biblioteca().buscar(codigo);
        if (material.isEmpty()) {
            System.out.println("No se encontro ningun material con ese codigo.");
            return;
        }

        System.out.println("Material a eliminar:");
        System.out.println(material.get().ficha());

        String confirmacion = leerTextoNoVacio("¿Confirma la eliminación? (s/n): ");
        if (confirmacion.equalsIgnoreCase("s")) {
            boolean eliminado = biblioteca().eliminar(codigo);
            if (eliminado) {
                System.out.println("Material eliminado correctamente.");
            } else {
                System.out.println("No se pudo eliminar el material.");
            }
        } else {
            System.out.println("Operacion cancelada.");
        }
    }

    private static void prestarMaterial() {
        String codigo = leerTextoNoVacio("Ingrese el codigo del material a prestar: ");
        Optional<Material> material = biblioteca().buscar(codigo);
        if (material.isEmpty()) {
            System.out.println("No se encontro ningun material con ese codigo.");
            return;
        }

        if (!(material.get() instanceof Prestable)) {
            System.out.println("Las revistas no son prestables.");
            return;
        }

        Prestable prestable = (Prestable) material.get();
        if (!prestable.estaDisponible()) {
            System.out.println("El libro ya se encuentra prestado.");
            return;
        }

        boolean prestado = prestable.prestar();
        if (prestado) {
            System.out.println("Prestamo realizado con exito.");
            System.out.println(material.get().ficha());
        } else {
            System.out.println("No se pudo realizar el prestamo.");
        }
    }

    private static void devolverMaterial() {
        String codigo = leerTextoNoVacio("Ingrese el codigo del material a devolver: ");
        Optional<Material> material = biblioteca().buscar(codigo);
        if (material.isEmpty()) {
            System.out.println("No se encontro ningun material con ese codigo.");
            return;
        }

        if (!(material.get() instanceof Prestable)) {
            System.out.println("Las revistas no son prestables y no requieren devolucion.");
            return;
        }

        Prestable prestable = (Prestable) material.get();
        if (prestable.estaDisponible()) {
            System.out.println("El libro ya esta disponible, no se puede devolver.");
            return;
        }

        boolean devuelto = prestable.devolver();
        if (devuelto) {
            System.out.println("Devolucion realizada con exito.");
            System.out.println(material.get().ficha());
        } else {
            System.out.println("No se pudo realizar la devolucion.");
        }
    }

    private static void guardarDatos() {
        try {
            SERVICE.guardar();
            System.out.println("Datos guardados en " + RUTA_BIN + ".");
        } catch (IOException e) {
            System.out.println("No se pudo guardar el archivo binario: " + e.getMessage());
        }
    }

    private static void exportarCsv() {
        try {
            SERVICE.exportarCsv();
            System.out.println("Catálogo exportado en " + RUTA_CSV + ".");
        } catch (IOException e) {
            System.out.println("No se pudo exportar el CSV: " + e.getMessage());
        }
    }

    private static void generarReporte() {
        try {
            SERVICE.generarReporte();
            System.out.println("Reporte generado en " + RUTA_REPORTE + ".");
        } catch (IOException e) {
            System.out.println("No se pudo generar el reporte: " + e.getMessage());
        }
    }

    private static void menuReportes() {
        int opcion;
        do {
            System.out.println();
            System.out.println("---- REPORTES ----");
            System.out.println("1. Materiales por tipo y año");
            System.out.println("2. Top autores");
            System.out.println("3. Promedio de paginas por decada");
            System.out.println("4. Resumen de disponibilidad");
            System.out.println("5. Buscar por texto");
            System.out.println("6. Material mas largo");
            System.out.println("7. Total de paginas");
            System.out.println("8. Top usuarios");
            System.out.println("9. Exportar catalogo");
            System.out.println("0. Volver");
            opcion = leerEntero("Seleccione un reporte: ");
            ejecutarReporte(opcion);
        } while (opcion != 0);
    }

    private static void ejecutarReporte(int opcion) {
        switch (opcion) {
            case 1:
                reportePorTipoYAño();
                break;
            case 2:
                reporteTopAutores();
                break;
            case 3:
                reportePromedioPorDecada();
                break;
            case 4:
                reporteResumenDisponibilidad();
                break;
            case 5:
                reporteBuscar();
                break;
            case 6:
                reporteMasLargo();
                break;
            case 7:
                reporteTotalPaginas();
                break;
            case 8:
                reporteTopUsuarios();
                break;
            case 9:
                reporteExportar();
                break;
            case 0:
                break;
            default:
                System.out.println("Opcion invalida. Intente de nuevo.");
                break;
        }
    }

    private static void reportePorTipoYAño() {
        int tipo;
        do {
            tipo = leerEntero("Tipo (1=Libro, 2=Revista): ");
            if (tipo != 1 && tipo != 2) {
                System.out.println("Opcion invalida. Debe ser 1 o 2.");
            }
        } while (tipo != 1 && tipo != 2);
        String tipoTexto = (tipo == 1) ? "Libro" : "Revista";
        int desde = leerEntero("Año desde: ");
        int hasta = leerEntero("Año hasta: ");

        List<Material> resultado = reportes().porTipoYAño(tipoTexto, desde, hasta);
        System.out.printf("Materiales encontrados: %d%n", resultado.size());
        for (Material material : resultado) {
            System.out.println(material.ficha());
        }
    }

    private static void reporteTopAutores() {
        int n = leerEnteroPositivo("Cuantos autores desea mostrar: ");
        List<AutorConteo> autores = reportes().topAutores(n);
        if (autores.isEmpty()) {
            System.out.println("No hay autores para mostrar.");
            return;
        }
        System.out.println("Libros por autor:");
        for (int i = 0; i < autores.size(); i++) {
            AutorConteo autor = autores.get(i);
            System.out.printf("%d. %s (%d)%n", (i + 1), autor.autor(), autor.cantidad());
        }
    }

    private static void reportePromedioPorDecada() {
        Map<Integer, Double> promedios = reportes().promedioPaginasPorDecada();
        if (promedios.isEmpty()) {
            System.out.println("No hay materiales registrados.");
            return;
        }
        for (Map.Entry<Integer, Double> entrada : promedios.entrySet()) {
            System.out.printf("%d: %s%n", entrada.getKey(), entrada.getValue());
        }
    }

    private static void reporteResumenDisponibilidad() {
        ResumenDisponibilidad resumen = reportes().resumenDisponibilidad();
        System.out.printf("Disponibles: %d%n", resumen.disponibles());
        System.out.printf("Prestados: %d%n", resumen.prestados());
        System.out.printf("No prestables: %d%n", resumen.noPrestables());
        System.out.printf(java.util.Locale.US, "Porcentaje prestados: %.1f%%%n", resumen.porcentajePrestados());
    }

    private static void reporteBuscar() {
        String texto = leerTextoNoVacio("Texto a buscar (titulo o autor): ");
        List<Material> resultados = reportes().buscar(texto);
        System.out.printf("Coincidencias: %d%n", resultados.size());
        for (Material material : resultados) {
            System.out.println(material.ficha());
        }
    }

    private static void reporteMasLargo() {
        Optional<Material> masLargo = reportes().masLargo();
        if (masLargo.isEmpty()) {
            System.out.println("No hay materiales registrados.");
            return;
        }
        System.out.println("Material con mas paginas:");
        System.out.println(masLargo.get().ficha());
        System.out.printf("Paginas: %d%n", masLargo.get().getPaginas());
    }

    private static void reporteTotalPaginas() {
        System.out.printf("Total de paginas: %d%n", reportes().totalPaginas());
    }

    private static void reporteTopUsuarios() {
        int n = leerEnteroPositivo("Cuantos usuarios desea mostrar: ");
        List<UsuarioConteo> usuarios = reportes().topUsuarios(n);
        if (usuarios.isEmpty()) {
            System.out.println("No hay prestamos registrados.");
            return;
        }
        System.out.println("Prestamos por usuario:");
        for (int i = 0; i < usuarios.size(); i++) {
            UsuarioConteo usuario = usuarios.get(i);
            System.out.printf("%d. %s (%d)%n", (i + 1), usuario.usuario(), usuario.cantidad());
        }
    }

    private static void reporteExportar() {
        System.out.println("---- CATALOGO ----");
        System.out.println(reportes().exportarReporte());
    }

    private static String leerTextoNoVacio(String mensaje) {
        String texto;
        do {
            System.out.print(mensaje);
            texto = SCANNER.nextLine().trim();
            if (texto.isEmpty()) {
                System.out.println("El valor no puede estar vacio. Intente de nuevo.");
            }
        } while (texto.isEmpty());
        return texto;
    }

    private static int leerEntero(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String entrada = SCANNER.nextLine().trim();
            try {
                return Integer.parseInt(entrada);
            } catch (NumberFormatException e) {
                System.out.println("Entrada invalida. Debe ingresar un numero entero.");
            }
        }
    }

    private static int leerEnteroPositivo(String mensaje) {
        int valor;
        do {
            valor = leerEntero(mensaje);
            if (valor <= 0) {
                System.out.println("El valor debe ser mayor que cero.");
            }
        } while (valor <= 0);
        return valor;
    }
}
