package principal;

import config.Configuracion;
import model.Coche;
import model.Propietario;
import service.ConcesionarioBD;
import service.CsvService;
import service.InformeService;

import java.util.List;
import java.util.Scanner;

/**
 * Menu principal por consola para gestionar el concesionario.
 */
public class Main {

    private static Scanner scanner = new Scanner(System.in);
    private static ConcesionarioBD bd = new ConcesionarioBD();
    private static CsvService csvService = new CsvService();
    private static InformeService informeService = new InformeService();

    public static void main(String[] args) {
        int opcion = -1;

        do {
            mostrarMenu();
            try {
                opcion = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                opcion = -1;
            }

            switch (opcion) {
                case 1 -> opcionConectarBBDD();
                case 2 -> bd.inicializarTablas();
                case 3 -> opcionRegistrarPropietario();
                case 4 -> opcionInsertarCoche();
                case 5 -> csvService.importarCochesCSV();
                case 6 -> opcionListarCochesConcesionario();
                case 7 -> bd.listarCochesPropietarios();
                case 8 -> opcionModificarCoche();
                case 9 -> opcionBorrarCoche();
                case 10 -> opcionRealizarTraspaso();
                case 11 -> opcionProcedimientoAlmacenado();
                case 12 -> informeService.generarInformeResumen();
                case 0 -> System.out.println("Saliendo...");
                default -> System.out.println("Opcion no valida.");
            }
        } while (opcion != 0);

        scanner.close();
    }

    private static void mostrarMenu() {
        System.out.println("\n--- MENU CONCESIONARIO (" + Configuracion.getDbActiva().toUpperCase() + ") ---");
        System.out.println("1. Conectar BBDD (MySQL / SQLite)");
        System.out.println("2. Inicializar / Crear Tablas");
        System.out.println("3. Registrar Propietario");
        System.out.println("4. Insertar Coche");
        System.out.println("5. Importar Coches (CSV)");
        System.out.println("6. Listar Coches (Concesionario)");
        System.out.println("7. Listar Coches (Propietarios)");
        System.out.println("8. Modificar Coche");
        System.out.println("9. Borrar Coche");
        System.out.println("10. Realizar Traspaso");
        System.out.println("11. Ejecutar Procedimiento Almacenado (Solo MySQL)");
        System.out.println("12. Generar Informe Resumen");
        System.out.println("0. Salir");
        System.out.print("Opcion: ");
    }

    private static void opcionConectarBBDD() {
        System.out.print("Elige BBDD (1 = MySQL, 2 = SQLite): ");
        String eleccion = scanner.nextLine().trim();
        if ("1".equals(eleccion)) {
            Configuracion.setDbActiva("mysql");
        } else if ("2".equals(eleccion)) {
            Configuracion.setDbActiva("sqlite");
        } else {
            System.out.println("Opcion incorrecta.");
            return;
        }

        if (bd.probarConexion()) {
            System.out.println("Conectado a " + Configuracion.getDbActiva().toUpperCase());
        } else {
            System.out.println("No se pudo conectar. Revisa config.properties.");
        }
    }

    private static void opcionRegistrarPropietario() {
        System.out.print("DNI: ");
        String dni = scanner.nextLine().trim();
        System.out.print("Nombre: ");
        String nombre = scanner.nextLine().trim();
        System.out.print("Apellidos: ");
        String apellidos = scanner.nextLine().trim();
        System.out.print("Telefono: ");
        String telefono = scanner.nextLine().trim();

        bd.registrarPropietario(new Propietario(0, dni, nombre, apellidos, telefono));
    }

    private static void opcionInsertarCoche() {
        System.out.print("Matricula: ");
        String matricula = scanner.nextLine().trim();
        System.out.print("Marca: ");
        String marca = scanner.nextLine().trim();
        System.out.print("Modelo: ");
        String modelo = scanner.nextLine().trim();
        System.out.print("Extras (separados por |): ");
        String extras = scanner.nextLine().trim();
        double precio = pedirDouble("Precio: ");

        bd.insertarCoche(new Coche(matricula, marca, modelo, extras, precio, null));
    }

    private static void opcionListarCochesConcesionario() {
        List<Coche> coches = bd.listarCochesConcesionario();
        if (coches.isEmpty()) {
            System.out.println("No hay coches en el concesionario.");
        } else {
            for (Coche c : coches) {
                System.out.println(c);
            }
        }
    }

    private static void opcionModificarCoche() {
        System.out.print("Matricula del coche a modificar: ");
        String matricula = scanner.nextLine().trim();
        if (!bd.existeCoche(matricula)) {
            System.out.println("No existe ningun coche con esa matricula.");
            return;
        }
        System.out.print("Nueva marca: ");
        String marca = scanner.nextLine().trim();
        System.out.print("Nuevo modelo: ");
        String modelo = scanner.nextLine().trim();
        System.out.print("Nuevos extras: ");
        String extras = scanner.nextLine().trim();
        double precio = pedirDouble("Nuevo precio: ");

        bd.modificarCoche(new Coche(matricula, marca, modelo, extras, precio, null));
    }

    private static void opcionBorrarCoche() {
        System.out.print("Matricula del coche a borrar: ");
        String matricula = scanner.nextLine().trim();
        bd.borrarCoche(matricula);
    }

    private static void opcionRealizarTraspaso() {
        System.out.print("DNI del comprador: ");
        String dni = scanner.nextLine().trim();
        System.out.print("Matricula del coche: ");
        String matricula = scanner.nextLine().trim();
        double monto = pedirDouble("Monto economico: ");

        bd.realizarTraspaso(dni, matricula, monto);
    }

    private static void opcionProcedimientoAlmacenado() {
        System.out.print("Marca a consultar: ");
        String marca = scanner.nextLine().trim();
        bd.ejecutarProcedimientoMarca(marca);
    }

    private static double pedirDouble(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            try {
                return Double.parseDouble(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Introduce un numero valido.");
            }
        }
    }
}