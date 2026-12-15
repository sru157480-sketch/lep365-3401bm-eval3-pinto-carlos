# LEP365 — Unidad 3: Persistencia de la biblioteca

Proyecto continuo de la Unidad 2. El CRUD y los reportes ya existían; en esta unidad se agregó persistencia: guardar el catálogo en disco, recuperarlo al iniciar y generar reportes en archivo.

## Datos del estudiante

- **Nombre completo:** Carlos Sair Pinto Páez
- **Cédula:** 32135266
- **Materia:** LEP365 — Lenguaje de Programación III
- **Sección:** 3401BM Remedial
- **Evaluación:** Unidad 3 — Persistencia de la biblioteca

## Video

- **Enlace del video:** *(https://youtu.be/KyrSjrDmQ3U)*

## Requisitos

- **Java 23 o superior.** El proyecto usa `record`, `Stream`, `Optional`, `toList()` y manejo de archivos con `Path`/`Files`.
- **Codificación UTF-8.** Compila con `-encoding UTF8`; el CSV y el reporte se escriben explícitamente en UTF-8.
- Sin librerías externas. Las pruebas usan un runner propio con aserciones.

## Compilar y ejecutar

Desde la carpeta del proyecto:

```powershell
javac -encoding UTF8 -d out *.java
java -cp out Main
```

Para ejecutar las pruebas:

```powershell
java -cp out Pruebas
```

El runner imprime `OK` o `FALLA` por cada prueba y termina con código de salida `1` si alguna falla.

> En IntelliJ usa un JDK 23 o superior. El proyecto incluye `.idea/encodings.xml` con UTF-8.

## Archivos de datos

- `datos/biblioteca.csv`: dataset inicial de 15 materiales, con encabezado y campos separados por `;`.
- `datos/biblioteca.bin`: archivo binario generado por la opción **9. Guardar**.
- `datos/reporte.txt`: reporte generado por la opción **11. Generar reporte**.

El repositorio entrega el CSV. El binario se crea en la primera ejecución cuando el usuario elige Guardar.

## Estrategia de carga

Al iniciar, `BibliotecaService.cargarInicial()` hace lo siguiente:

1. Intenta cargar `datos/biblioteca.bin`.
2. Si el binario no existe, carga `datos/biblioteca.csv`.
3. Si el binario está vacío, truncado o corrupto, muestra un mensaje claro y cae al CSV sin borrar el archivo corrupto y sin mostrar un stack trace.
4. Si tampoco existe el CSV, inicia con una biblioteca vacía y lo informa.

La iniciativa está en el servicio, no en `Main`: el servicio depende de la interfaz `Repositorio`, no de una implementación concreta.

### Cómo simular un binario corrupto

Para comprobar el tercer caso, primero genera el binario con la opción **9. Guardar**. Después sobrescribe el archivo con texto plano desde la terminal de IntelliJ.

**Si el prompt muestra `C:\...>` (CMD):**

```cmd
echo archivo corrupto> "C:\Users\Carlos Sair\Desktop\evaluacion unidad 3\datos\biblioteca.bin"
```

**Si el prompt muestra `PS C:\...>` (PowerShell):**

```powershell
Set-Content -Path "C:\Users\Carlos Sair\Desktop\evaluacion unidad 3\datos\biblioteca.bin" -Value "archivo corrupto" -Encoding UTF8
```

Para verificarlo en CMD:

```cmd
type "C:\Users\Carlos Sair\Desktop\evaluacion unidad 3\datos\biblioteca.bin"
```

Para verificarlo en PowerShell:

```powershell
Get-Content "C:\Users\Carlos Sair\Desktop\evaluacion unidad 3\datos\biblioteca.bin"
```

Debe imprimir `archivo corrupto`.

**¿Por qué funciona?** El texto reemplaza los bytes que `ObjectInputStream` espera leer (el encabezado de serialización), por eso la carga lanza `StreamCorruptedException`. El archivo sigue existiendo: no se borra automáticamente. Al reiniciar, `cargarInicial()` avisa con un mensaje claro, cae al CSV y continúa con los 15 materiales, sin mostrar un stack trace. Esto verifica la robustez y la estrategia de fallback.

Para volver al caso normal, elimina `datos/biblioteca.bin` y vuelve a elegir **9. Guardar**.

## Diseño

### Repositorio

- `Repositorio` es la interfaz con `cargar()` y `guardar(List<Material>)`.
- `RepositorioBinario` serializa una `List<Material>` con `ObjectOutputStream` y la recupera con `ObjectInputStream`.
- `RepositorioCsv` lee y escribe el catálogo en texto con separador `;`, encabezado y validación de 9 campos por línea.
- `BibliotecaService` usa ambos repositorios y expone `cargarInicial()`, `guardar()`, `exportarCsv()` y `generarReporte()`.

### Serialización

- `Material` implementa `Serializable` y declara `serialVersionUID`.
- `Libro` y `Revista` también declaran `serialVersionUID`.
- Por polimorfismo, la lista guardada puede contener libros y revistas.
- El estado de disponibilidad de los libros también se conserva.

### CSV

- UTF-8 explícito con `Files.newBufferedReader` y `Files.newBufferedWriter`.
- Encabezado:
  ```text
  codigo;tipo;titulo;anio;paginas;autor;numero;periodicidad;disponible
  ```
- Los títulos con `;`, comillas o saltos de línea se escriben entre comillas dobles y las comillas internas se duplican.
- El lector respeta comillas, valida la cantidad de campos y avisa con mensajes claros cuando hay datos inválidos.

### Atomicidad y robustez

- Los guardados binario, CSV y de reporte escriben primero un archivo temporal.
- Luego usan `Files.move` con `ATOMIC_MOVE`; si el sistema no lo soporta, hacen fallback a `REPLACE_EXISTING`.
- Si falla el guardado, se elimina el temporal y se conserva el archivo anterior.
- Todos los recursos se cierran con try-with-resources.
- Se distinguen archivo inexistente, vacío, truncado y corrupto.

### Reporte a archivo

`datos/reporte.txt` incluye:

- fecha y hora de generación;
- total de materiales y total de páginas;
- top de autores;
- resumen de disponibilidad;
- catálogo con código, título y tipo.

### Capa de la Unidad 2

Se conservan los reportes con Streams y Collectors en `Reportes.java`:

- `List`/`Map`, `Optional`, `record` y `Collectors`.
- `porTipoYAño(...)` y el alias `porTipoYAnio(...)` exigido por el enunciado anterior.
- Sin `for`, `while`, `if/else`, acumuladores mutables ni impresión dentro de `Reportes`.

## Menú

```text
==== BIBLIOTECA LEP365 | UNIDAD 3 ====
1. Registrar material
2. Listar materiales
3. Buscar por código
4. Actualizar material
5. Eliminar material
6. Prestar material
7. Devolver material
8. Reportes
9. Guardar
10. Exportar CSV
11. Generar reporte
0. Salir
```

## Pruebas

`Pruebas.java` usa archivos temporales (`Files.createTempDirectory`) y los limpia al final.

| N° | Prueba | Resultado esperado | Resultado |
|---:|---|---|---|
| 1 | `porTipoYAño` filtra, ordena y no distingue mayúsculas | 7 libros entre 1960 y 1989 en orden por título; 5 revistas entre 2020 y 2024 | OK |
| 2 | `topAutores(3)` cuenta y desempata | García Márquez 3; Allende 2; Borges 2 | OK |
| 3 | `promedioPaginasPorDecada()` agrupa y promedia | 1940: 160.0; 1950: 320.0; 1960: 437.0; 1980: 320.25; 2020: 92.0 | OK |
| 4 | `resumenDisponibilidad()` distingue estados | 7 disponibles, 3 prestados, 5 no prestables, 30.0 % | OK |
| 5 | `buscar(...)` | 3 coincidencias para `garcía`, `garcia` y `GARCÍA`; 2 para `borges` | OK |
| 6 | `masLargo()` | `Optional` con Rayuela (600 páginas) | OK |
| 7 | `totalPaginas()` | 3692 | OK |
| 8 | `topUsuarios(2)` cuenta y desempata | Luis 3; Marta 3 | OK |
| 9 | `exportarReporte()` | 15 líneas, incluye `LIB-001` y `REV-005` | OK |
| 10 | Casos vacíos | `masLargo()` vacío; `buscar` y `porTipoYAño` devuelven listas vacías; `totalPaginas()` = 0 | OK |
| 11 | Round-trip binario | Conserva 15 materiales, títulos, autor, páginas y disponibilidad | OK |
| 12 | Round-trip CSV con caracteres especiales | Conserva títulos con `;` y comillas | OK |
| 13 | Archivo binario inexistente | `cargar()` lanza `IOException` con mensaje | OK |
| 14 | Archivo binario corrupto | Lanza `IOException` con mensaje y no borra el archivo | OK |
| 15 | Servicio con binario corrupto | Avisa, carga 15 materiales desde CSV y no borra el binario | OK |
| 16 | Reporte a archivo | Incluye fecha, totales, autores, disponibilidad y catálogo | OK |

Salida del runner:

```text
Pruebas ejecutadas: 16 | Correctas: 16 | Fallidas: 0
```
