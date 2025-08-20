package main.ui;

import main.db.DatabaseConnection;
import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class LoginScreen extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;

    public LoginScreen() {
        setTitle("Akademik Randevu Sistemi - Giriş");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);

        // Ana panel ve düzen
        JPanel mainPanel = new JPanel();
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        mainPanel.setLayout(new BorderLayout(10, 10));

        // Başlık etiketi
        JLabel titleLabel = new JLabel("Sisteme Giriş", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Giriş formu paneli
        JPanel formPanel = new JPanel(new GridLayout(4, 1, 10, 10));

        // Kullanıcı adı alanı
        usernameField = new JTextField();
        usernameField.setBorder(BorderFactory.createTitledBorder("Kullanıcı Adı"));

        // Şifre alanı
        passwordField = new JPasswordField();
        passwordField.setBorder(BorderFactory.createTitledBorder("Şifre"));

        // Giriş butonu
        JButton loginButton = new JButton("Giriş Yap");
        loginButton.setBackground(new Color(45, 140, 240));
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);

        // Giriş formunu oluştur
        formPanel.add(usernameField);
        formPanel.add(passwordField);
        formPanel.add(new JLabel()); // boşluk için
        formPanel.add(loginButton);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        add(mainPanel);
        setVisible(true);

        loginButton.addActionListener(e -> authenticate());
    }

    // Kullanıcı adı ve şifre ile veritabanında doğrulama yapar
    private void authenticate() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        String query = "SELECT * FROM users WHERE username = ? AND password = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, username);
            stmt.setString(2, password);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String role = rs.getString("role");
                JOptionPane.showMessageDialog(this, "Giriş başarılı!");

                dispose(); // Login ekranını kapat

                if (role.equals("student")) {
                    new StudentPanel(username); // öğrenci arayüzü
                } else if (role.equals("instructor")) {
                    new InstructorPanel(username); // öğretim üyesi arayüzü
                }

            } else {
                JOptionPane.showMessageDialog(this, "Geçersiz kullanıcı adı veya şifre.");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Hata: " + e.getMessage());
        }
    }
}
