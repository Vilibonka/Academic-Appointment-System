import main.db.DatabaseConnection; // Veritabanı bağlantısı için gerekli sınıf.
import main.db.SchemaInitializer; // Veritabanı şemasını başlatmak için gerekli sınıf.
import main.ui.LoginScreen;

public class App {
    public static void main(String[] args) {
        // DatabaseConnection.getConnection(); // Eğer veritabanı bağlantısı başarılıysa, bu satırı kaldırabilirsiniz.
        // SchemaInitializer.initialize(); // Veritabanı daha önce oluşturulduysa gerek yok. Eğer veritabanı yoksa bu satırı açabilirsiniz.
        new LoginScreen();
    }
}
