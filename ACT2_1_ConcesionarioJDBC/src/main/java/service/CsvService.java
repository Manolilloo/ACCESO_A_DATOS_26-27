package service;

import config.Configuracion;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Se encarga de leer el CSV e importar los coches en bloque usando transacciones.
 */
public class CsvService {

    /**
     * Lee el fichero CSV y mete todos los coches de golpe (batch).
     * Si una linea falla, hace rollback y no guarda ninguno.
     */
    public void importarCochesCSV() {
        String rutaCsv = Configuracion.getRutaCsv();
        String sql = "INSERT INTO coches (matricula, marca, modelo, extras, precio, id_propietario) VALUES (?, ?, ?, ?, ?, NULL)";
        Connection conn = null;

        try (BufferedReader br = new BufferedReader(new FileReader(rutaCsv))) {
            conn = Configuracion.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                br.readLine(); // nos saltamos la primera linea de cabecera
                String linea;
                int contador = 0;

                while ((linea = br.readLine()) != null) {
                    if (linea.trim().isEmpty()) continue;

                    String[] partes = linea.split(";");
                    if (partes.length < 5) {
                        throw new IOException("Linea mal formada: " + linea);
                    }

                    pstmt.setString(1, partes[0].trim());
                    pstmt.setString(2, partes[1].trim());
                    pstmt.setString(3, partes[2].trim());
                    pstmt.setString(4, partes[3].trim());
                    pstmt.setDouble(5, Double.parseDouble(partes[4].trim()));

                    pstmt.addBatch();
                    contador++;
                }

                pstmt.executeBatch();
                conn.commit();
                System.out.println("CSV importado correctamente (" + contador + " coches).");
            }

        } catch (IOException | NumberFormatException | SQLException e) {
            System.err.println("Error importando CSV, haciendo rollback: " + e.getMessage());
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
}