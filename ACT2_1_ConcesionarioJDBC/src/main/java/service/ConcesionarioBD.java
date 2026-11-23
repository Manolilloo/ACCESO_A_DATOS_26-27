package service;

import config.Configuracion;
import model.Coche;
import model.Propietario;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones principales contra la base de datos: crear tablas, CRUD, traspasos y procedimiento almacenado.
 */
public class ConcesionarioBD {

    /**
     * Prueba si la conexion con la BBDD actual funciona.
     */
    public boolean probarConexion() {
        try (Connection conn = Configuracion.getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("Error al conectar con " + Configuracion.getDbActiva() + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Crea la BBDD (en MySQL), las 3 tablas y el procedimiento almacenado desde Java.
     */
    public void inicializarTablas() {
        boolean esSqlite = "sqlite".equalsIgnoreCase(Configuracion.getDbActiva());

        if (!esSqlite) {
            try (Connection connServer = Configuracion.getConnectionServidorMySQL();
                 Statement stmtServer = connServer.createStatement()) {
                stmtServer.execute("CREATE DATABASE IF NOT EXISTS concesionario;");
            } catch (SQLException e) {
                System.err.println("Error creando la BBDD en MySQL: " + e.getMessage());
                return;
            }
        }

        String sqlPropietarios = esSqlite
                ? "CREATE TABLE IF NOT EXISTS propietarios (" +
                " id_propietario INTEGER PRIMARY KEY AUTOINCREMENT," +
                " dni VARCHAR(10) NOT NULL UNIQUE," +
                " nombre VARCHAR(100) NOT NULL," +
                " apellidos VARCHAR(150) NOT NULL," +
                " telefono VARCHAR(15));"
                : "CREATE TABLE IF NOT EXISTS propietarios (" +
                " id_propietario INT AUTO_INCREMENT PRIMARY KEY," +
                " dni VARCHAR(10) NOT NULL UNIQUE," +
                " nombre VARCHAR(100) NOT NULL," +
                " apellidos VARCHAR(150) NOT NULL," +
                " telefono VARCHAR(15));";

        String sqlCoches = "CREATE TABLE IF NOT EXISTS coches (" +
                " matricula VARCHAR(10) PRIMARY KEY," +
                " marca VARCHAR(50) NOT NULL," +
                " modelo VARCHAR(50) NOT NULL," +
                " extras VARCHAR(255)," +
                " precio DECIMAL(10,2) NOT NULL," +
                " id_propietario INT NULL," +
                " FOREIGN KEY (id_propietario) REFERENCES propietarios(id_propietario));";

        String sqlTraspasos = esSqlite
                ? "CREATE TABLE IF NOT EXISTS traspasos (" +
                " id_traspaso INTEGER PRIMARY KEY AUTOINCREMENT," +
                " matricula_coche VARCHAR(10) NOT NULL," +
                " id_vendedor INT NULL," +
                " id_comprador INT NOT NULL," +
                " monto_economico DECIMAL(10,2) NOT NULL," +
                " FOREIGN KEY (matricula_coche) REFERENCES coches(matricula)," +
                " FOREIGN KEY (id_vendedor) REFERENCES propietarios(id_propietario)," +
                " FOREIGN KEY (id_comprador) REFERENCES propietarios(id_propietario));"
                : "CREATE TABLE IF NOT EXISTS traspasos (" +
                " id_traspaso INT AUTO_INCREMENT PRIMARY KEY," +
                " matricula_coche VARCHAR(10) NOT NULL," +
                " id_vendedor INT NULL," +
                " id_comprador INT NOT NULL," +
                " monto_economico DECIMAL(10,2) NOT NULL," +
                " FOREIGN KEY (matricula_coche) REFERENCES coches(matricula)," +
                " FOREIGN KEY (id_vendedor) REFERENCES propietarios(id_propietario)," +
                " FOREIGN KEY (id_comprador) REFERENCES propietarios(id_propietario));";

        try (Connection conn = Configuracion.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(sqlPropietarios);
            stmt.execute(sqlCoches);
            stmt.execute(sqlTraspasos);
            System.out.println("Tablas listas en " + Configuracion.getDbActiva().toUpperCase());

            if (!esSqlite) {
                stmt.execute("DROP PROCEDURE IF EXISTS sp_coches_por_marca");
                String sqlSP = "CREATE PROCEDURE sp_coches_por_marca(IN p_marca VARCHAR(50), OUT p_total INT) " +
                        "BEGIN SELECT COUNT(*) INTO p_total FROM coches WHERE marca = p_marca; END";
                stmt.execute(sqlSP);
                System.out.println("Procedimiento sp_coches_por_marca creado.");
            }
        } catch (SQLException e) {
            System.err.println("Error inicializando tablas: " + e.getMessage());
        }
    }

    /**
     * Inserta un nuevo propietario. Controla si el DNI ya existe.
     */
    public void registrarPropietario(Propietario p) {
        String sql = "INSERT INTO propietarios (dni, nombre, apellidos, telefono) VALUES (?, ?, ?, ?)";
        try (Connection conn = Configuracion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, p.getDni());
            pstmt.setString(2, p.getNombre());
            pstmt.setString(3, p.getApellidos());
            pstmt.setString(4, p.getTelefono());
            pstmt.executeUpdate();
            System.out.println("Propietario registrado.");
        } catch (SQLException e) {
            System.err.println("Error al registrar propietario (DNI repetido o fallo SQL): " + e.getMessage());
        }
    }

    /**
     * Inserta un coche nuevo sin propietario (se queda en el concesionario).
     */
    public void insertarCoche(Coche c) {
        String sql = "INSERT INTO coches (matricula, marca, modelo, extras, precio, id_propietario) VALUES (?, ?, ?, ?, ?, NULL)";
        try (Connection conn = Configuracion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, c.getMatricula());
            pstmt.setString(2, c.getMarca());
            pstmt.setString(3, c.getModelo());
            pstmt.setString(4, c.getExtras());
            pstmt.setDouble(5, c.getPrecio());
            pstmt.executeUpdate();
            System.out.println("Coche guardado en el concesionario.");
        } catch (SQLException e) {
            System.err.println("Error al insertar coche (matricula duplicada o fallo SQL): " + e.getMessage());
        }
    }

    /**
     * Devuelve los coches que no tienen propietario (id_propietario IS NULL).
     */
    public List<Coche> listarCochesConcesionario() {
        List<Coche> lista = new ArrayList<>();
        String sql = "SELECT * FROM coches WHERE id_propietario IS NULL";

        try (Connection conn = Configuracion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                int idProp = rs.getInt("id_propietario");
                Integer idPropietario = rs.wasNull() ? null : idProp;
                lista.add(new Coche(
                        rs.getString("matricula"),
                        rs.getString("marca"),
                        rs.getString("modelo"),
                        rs.getString("extras"),
                        rs.getDouble("precio"),
                        idPropietario
                ));
            }
        } catch (SQLException e) {
            System.err.println("Error listando coches: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Muestra los coches que ya tienen dueno haciendo un INNER JOIN con propietarios.
     */
    public void listarCochesPropietarios() {
        String sql = "SELECT c.matricula, c.marca, c.modelo, c.extras, c.precio, p.dni, p.nombre, p.apellidos " +
                "FROM coches c INNER JOIN propietarios p ON c.id_propietario = p.id_propietario";

        try (Connection conn = Configuracion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            boolean hayDatos = false;
            while (rs.next()) {
                hayDatos = true;
                System.out.printf("[%s] %s %s | Extras: %s | Precio: %.2f€ | Dueno: %s %s (DNI: %s)%n",
                        rs.getString("matricula"), rs.getString("marca"), rs.getString("modelo"),
                        rs.getString("extras"), rs.getDouble("precio"),
                        rs.getString("nombre"), rs.getString("apellidos"), rs.getString("dni"));
            }
            if (!hayDatos) {
                System.out.println("No hay coches vendidos todavia.");
            }
        } catch (SQLException e) {
            System.err.println("Error en el listado con JOIN: " + e.getMessage());
        }
    }

    /**
     * Actualiza los datos de un coche buscando por su matricula.
     */
    public void modificarCoche(Coche c) {
        String sql = "UPDATE coches SET marca = ?, modelo = ?, extras = ?, precio = ? WHERE matricula = ?";
        try (Connection conn = Configuracion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, c.getMarca());
            pstmt.setString(2, c.getModelo());
            pstmt.setString(3, c.getExtras());
            pstmt.setDouble(4, c.getPrecio());
            pstmt.setString(5, c.getMatricula());

            int filas = pstmt.executeUpdate();
            System.out.println(filas > 0 ? "Coche modificado." : "No existe esa matricula.");
        } catch (SQLException e) {
            System.err.println("Error modificando coche: " + e.getMessage());
        }
    }

    /**
     * Borra un coche por matricula.
     */
    public void borrarCoche(String matricula) {
        String sql = "DELETE FROM coches WHERE matricula = ?";
        try (Connection conn = Configuracion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, matricula);
            int filas = pstmt.executeUpdate();
            System.out.println(filas > 0 ? "Coche borrado." : "No existe esa matricula.");
        } catch (SQLException e) {
            System.err.println("No se pudo borrar (puede tener traspasos asociados): " + e.getMessage());
        }
    }

    /**
     * Realiza un traspaso usando transaccion (commit/rollback).
     * Comprueba antes que existan tanto el comprador como el coche.
     */
    public void realizarTraspaso(String dniComprador, String matricula, double monto) {
        Connection conn = null;
        try {
            conn = Configuracion.getConnection();
            conn.setAutoCommit(false);

            Integer idComprador = obtenerIdPropietario(conn, dniComprador);
            if (idComprador == null) {
                System.err.println("No existe ningun cliente con DNI " + dniComprador);
                conn.rollback();
                return;
            }

            Integer idVendedor = null;
            try (PreparedStatement pstmt = conn.prepareStatement("SELECT id_propietario FROM coches WHERE matricula = ?")) {
                pstmt.setString(1, matricula);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (!rs.next()) {
                        System.err.println("No existe ningun coche con matricula " + matricula);
                        conn.rollback();
                        return;
                    }
                    int idProp = rs.getInt("id_propietario");
                    if (!rs.wasNull()) {
                        idVendedor = idProp;
                    }
                }
            }

            if (idVendedor != null && idVendedor.equals(idComprador)) {
                System.err.println("Ese coche ya pertenece a ese comprador.");
                conn.rollback();
                return;
            }

            String sqlTraspaso = "INSERT INTO traspasos (matricula_coche, id_vendedor, id_comprador, monto_economico) VALUES (?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sqlTraspaso)) {
                pstmt.setString(1, matricula);
                if (idVendedor == null) pstmt.setNull(2, Types.INTEGER);
                else pstmt.setInt(2, idVendedor);
                pstmt.setInt(3, idComprador);
                pstmt.setDouble(4, monto);
                pstmt.executeUpdate();
            }

            try (PreparedStatement pstmt = conn.prepareStatement("UPDATE coches SET id_propietario = ? WHERE matricula = ?")) {
                pstmt.setInt(1, idComprador);
                pstmt.setString(2, matricula);
                pstmt.executeUpdate();
            }

            conn.commit();
            System.out.println("Traspaso realizado correctamente.");

        } catch (SQLException e) {
            System.err.println("Fallo en el traspaso, haciendo rollback: " + e.getMessage());
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                }
            }
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                }
            }
        }
    }

    /**
     * Llama al procedimiento almacenado sp_coches_por_marca (solo funciona en MySQL).
     */
    public void ejecutarProcedimientoMarca(String marca) {
        if ("sqlite".equalsIgnoreCase(Configuracion.getDbActiva())) {
            System.out.println("SQLite no soporta procedimientos almacenados. Cambia a MySQL.");
            return;
        }

        try (Connection conn = Configuracion.getConnection();
             CallableStatement cstmt = conn.prepareCall("{CALL sp_coches_por_marca(?, ?)}")) {

            cstmt.setString(1, marca);
            cstmt.registerOutParameter(2, Types.INTEGER);
            cstmt.execute();

            System.out.println("Total de coches de la marca " + marca + ": " + cstmt.getInt(2));
        } catch (SQLException e) {
            System.err.println("Error ejecutando procedimiento: " + e.getMessage());
        }
    }

    public boolean existeCoche(String matricula) {
        try (Connection conn = Configuracion.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT 1 FROM coches WHERE matricula = ?")) {
            pstmt.setString(1, matricula);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private Integer obtenerIdPropietario(Connection conn, String dni) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement("SELECT id_propietario FROM propietarios WHERE dni = ?")) {
            pstmt.setString(1, dni);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getInt("id_propietario") : null;
            }
        }
    }
}