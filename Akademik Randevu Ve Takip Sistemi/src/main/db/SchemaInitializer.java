package main.db;

import java.sql.Connection;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.SQLException;

public class SchemaInitializer {
    public static void initialize() {
        Connection conn = null;
        Statement stmt = null;

        try {
            conn = DatabaseConnection.getConnection();
            if (conn == null || conn.isClosed()) {
                System.out.println("Veritabanı bağlantısı alınamadı.");
                return;
            }

            String sql = Files.readString(Paths.get("database/schema.sql"));
            stmt = conn.createStatement();
            stmt.executeUpdate(sql);

            System.out.println("Veritabanı şeması başarıyla uygulandı.");
        } catch (Exception e) {
            System.out.println("Şema oluşturulurken hata: " + e.getMessage());
        } finally {
            try {
                if (stmt != null && !stmt.isClosed()) {
                    stmt.close();
                }
                if (conn != null && !conn.isClosed()) {
                    conn.close();
                    System.out.println("Veritabanı bağlantısı kapatıldı.");
                }
            } catch (SQLException e) {
                System.out.println("Bağlantı kapatılırken hata: " + e.getMessage());
            }
        }
    }
}
