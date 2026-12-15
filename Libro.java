public class Libro extends Material implements Prestable {
    private static final long serialVersionUID = 1L;

    private String autor;
    private boolean disponible;

    public Libro(String codigo, String titulo, int año, int paginas, String autor) {
        super(codigo, titulo, año, paginas);
        this.autor = autor;
        this.disponible = true;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = autor;
    }

    @Override
    public String textoBusqueda() {
        return Material.normalizar(getTitulo() + " " + autor);
    }

    @Override
    public String tipo() {
        return "Libro";
    }

    @Override
    public String ficha() {
        String estado = disponible ? "Disponible" : "Prestado";
        return String.format(
                "[%s] Codigo: %s | Titulo: %s | Año: %d | Paginas: %d | Autor: %s | Estado: %s",
                tipo(), getCodigo(), getTitulo(), getAño(), getPaginas(), autor, estado);
    }

    @Override
    public boolean prestar() {
        if (!disponible) {
            return false;
        }
        disponible = false;
        return true;
    }

    @Override
    public boolean devolver() {
        if (disponible) {
            return false;
        }
        disponible = true;
        return true;
    }

    @Override
    public boolean estaDisponible() {
        return disponible;
    }
}
