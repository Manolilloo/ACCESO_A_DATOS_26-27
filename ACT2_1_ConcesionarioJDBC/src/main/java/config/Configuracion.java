package config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Lee el fichero config.properties y nos da las conexiones a MySQL o SQLite.
 */
public class Configuracion {

    private static Properties props = new Properties();
    private static String dbActiva;

    static {
        try (InputStream input = Configuracion.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                System.err.println("No se encuentra config.properties");
            } else {
                props.load(input);
                dbActiva = props.getProperty("db.activa", "mysql");
            }
        } catch (Exception e) {
            System.err.println("Error leyendo config.properties: " + e.getMessage());
        }
    }

    public static String getDbActiva() {
        return dbActiva;
    }

    public static void setDbActiva(String nuevaDb) {
        dbActiva = nuevaDb.toLowerCase();
    }

    public static String getRutaCsv() {
        return props.getProperty("ruta.csv", "datos/ejemploCSV.csv");
    }

    public static String getRutaInforme() {
        return props.getProperty("ruta.informe", "informe_concesionario.txt");
    }

    /**
     * Devuelve una conexion abierta a la BBDD que este seleccionada (MySQL o SQLite).
     * En SQLite activa las claves foraneas porque vienen desactivadas por defecto.
     */
    public static Connection getConnection() throws SQLException {
        try {
            if ("sqlite".equalsIgnoreCase(dbActiva)) {
                Class.forName(props.getProperty("sqlite.driver"));
                Connection conn = DriverManager.getConnection(props.getProperty("sqlite.url"));
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("PRAGMA foreign_keys = ON;");
                }
                return conn;
            } else {
                Class.forName(props.getProperty("mysql.driver"));
                return DriverManager.getConnection(
                        props.getProperty("mysql.url"),
                        props.getProperty("mysql.user"),
                        props.getProperty("mysql.pass")
                );
            }
        } catch (ClassNotFoundException e) {
            throw new SQLException("Falta el driver JDBC: " + e.getMessage());
        }
    }

    /**
     * Conecta directamente al servidor MySQL sin elegir base de datos,
     * para poder hacer el CREATE DATABASE desde Java.
     */
    public static Connection getConnectionServidorMySQL() throws SQLException {
        try {
            Class.forName(props.getProperty("mysql.driver"));
            return DriverManager.getConnection(
                    props.getProperty("mysql.url.servidor"),
                    props.getProperty("mysql.user"),
                    props.getProperty("mysql.pass")
            );
        } catch (ClassNotFoundException e) {
            throw new SQLException("Falta el driver MySQL: " + e.getMessage());
        }
    }
}