import java.io.Serializable;
import java.text.Normalizer;

public abstract class Material implements Serializable {
    private static final long serialVersionUID = 1L;

    private String codigo;
    private String titulo;
    private int año;
    private int paginas;

    public Material(String codigo, String titulo, int año, int paginas) {
        this.codigo = codigo;
        this.titulo = titulo;
        this.año = año;
        this.paginas = paginas;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public int getAño() {
        return año;
    }

    public void setAño(int año) {
        this.año = año;
    }

    public int getPaginas() {
        return paginas;
    }

    public void setPaginas(int paginas) {
        this.paginas = paginas;
    }

    public String textoBusqueda() {
        return normalizar(titulo);
    }

    public static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
    }

    public abstract String tipo();

    public abstract String ficha();
}
