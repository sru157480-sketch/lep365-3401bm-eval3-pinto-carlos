import java.time.LocalDate;

public record Prestamo(int cedula, String usuario, String codigoMaterial, LocalDate fecha) {
}
