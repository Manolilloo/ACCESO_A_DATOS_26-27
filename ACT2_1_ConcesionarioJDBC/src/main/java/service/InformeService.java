package service;

import config.Configuracion;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Genera el fichero informe_concesionario.txt con las estadisticas de la BBDD.
 */
public class InformeService {

    /**
     * Escribe el total de coches, el listado por marca y el extra mas repetido en un txt.
     */
    public void generarInformeResumen() {
        String rutaInforme = Configuracion.getRutaInforme();

        try (Connection conn = Configuracion.getConnection();
             PrintWriter pw = new PrintWriter(new FileWriter(rutaInforme))) {

            pw.println("INFORME DEL CONCESIONARIO (" + Configuracion.getDbActiva().toUpperCase() + ")");
            pw.println();

            int totalCoches = 0;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS total FROM coches")) {
                if (rs.next()) {
                    totalCoches = rs.getInt("total");
                }
            }
            pw.println("Total de coches registrados: " + totalCoches);
            pw.println();

            pw.println("Coches agrupados por marca:");
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT marca, COUNT(*) AS cantidad FROM coches GROUP BY marca ORDER BY marca")) {
                while (rs.next()) {
                    String marca = rs.getString("marca");
                    pw.println("- " + marca + " (" + rs.getInt("cantidad") + "):");

                    try (PreparedStatement pstmt = conn.prepareStatement("SELECT matricula, modelo, precio FROM coches WHERE marca = ?")) {
                        pstmt.setString(1, marca);
                        try (ResultSet rsCoches = pstmt.executeQuery()) {
                            while (rsCoches.next()) {
                                pw.printf("   * [%s] %s - %.2f€%n",
                                        rsCoches.getString("matricula"),
                                        rsCoches.getString("modelo"),
                                        rsCoches.getDouble("precio"));
                            }
                        }
                    }
                }
            }
            pw.println();

            Map<String, Integer> conteoExtras = new HashMap<>();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT extras FROM coches")) {
                while (rs.next()) {
                    String extrasStr = rs.getString("extras");
                    if (extrasStr != null && !extrasStr.trim().isEmpty()) {
                        for (String extra : extrasStr.split("\\|")) {
                            String limpio = extra.trim();
                            if (!limpio.isEmpty()) {
                                conteoExtras.put(limpio, conteoExtras.getOrDefault(limpio, 0) + 1);
                            }
                        }
                    }
                }
            }

            String extraTop = "Ninguno";
            int max = 0;
            for (Map.Entry<String, Integer> entry : conteoExtras.entrySet()) {
                if (entry.getValue() > max) {
                    max = entry.getValue();
                    extraTop = entry.getKey();
                }
            }

            pw.println("Extra mas repetido: " + extraTop + (max > 0 ? " (" + max + " veces)" : ""));
            System.out.println("Informe guardado en " + rutaInforme);

        } catch (SQLException | IOException e) {
            System.err.println("Error generando el informe: " + e.getMessage());
        }
    }
}