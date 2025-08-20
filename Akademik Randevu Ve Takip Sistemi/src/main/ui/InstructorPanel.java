package main.ui;

import main.db.DatabaseConnection;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

public class InstructorPanel extends JFrame {

    private JTable calendarTable;
    private DefaultTableModel calendarModel;

    private String instructorUsername;
    private DefaultListModel<String> requestListModel;
    private JList<String> requestList;
    private Map<String, Integer> requestIdMap;

    private JButton approveButton, rejectButton, refreshButton, suggestButton;
    private JTextField dateField, startTimeField, endTimeField, suggestTimeField;
    private JButton availabilityButton;

    public InstructorPanel(String instructorUsername) {
        this.instructorUsername = instructorUsername;

        // JFrame ayarları
        setTitle("Öğretim Üyesi Paneli");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Başlık
        JLabel header = new JLabel("Akademik Randevu Takip Sistemi - Öğretim Üyesi", SwingConstants.CENTER);
        header.setFont(new Font("Arial", Font.BOLD, 18));
        add(header, BorderLayout.NORTH);

        // Randevu Talepleri Listesi 
        requestListModel = new DefaultListModel<>();
        requestList = new JList<>(requestListModel);
        requestList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        requestIdMap = new HashMap<>();
        JScrollPane listScrollPane = new JScrollPane(requestList);
        listScrollPane.setBorder(BorderFactory.createTitledBorder("Bekleyen Randevular"));

        // Randevu Yönetimi Butonları
        approveButton = new JButton("Onayla");
        rejectButton = new JButton("Reddet");
        refreshButton = new JButton("Yenile");
        suggestButton = new JButton("Saat Öner");
        suggestTimeField = new JTextField(5);

        // Randevu Yönetimi Buton Paneli
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonPanel.setBorder(BorderFactory.createTitledBorder("Randevu Yönetimi"));
        buttonPanel.add(approveButton);
        buttonPanel.add(rejectButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(new JLabel("Yeni Saat (HH:MM):"));
        buttonPanel.add(suggestTimeField);
        buttonPanel.add(suggestButton);

        // Müsaitlik Ekleme Paneli
        dateField = new JTextField();
        startTimeField = new JTextField();
        endTimeField = new JTextField();
        availabilityButton = new JButton("Müsaitlik Ekle");

        // Müsaitlik Ekleme Paneli
        JPanel availabilityPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        availabilityPanel.setBorder(BorderFactory.createTitledBorder("Yeni Müsaitlik Ekle"));
        availabilityPanel.add(new JLabel("Tarih (YYYY-MM-DD):"));
        availabilityPanel.add(dateField);
        availabilityPanel.add(new JLabel("Başlangıç Saati (HH:MM):"));
        availabilityPanel.add(startTimeField);
        availabilityPanel.add(new JLabel("Bitiş Saati (HH:MM):"));
        availabilityPanel.add(endTimeField);
        availabilityPanel.add(new JLabel(""));
        availabilityPanel.add(availabilityButton);

        // Takvim Tablosu
        calendarModel = new DefaultTableModel();
        calendarTable = new JTable(calendarModel) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        // Takvim hücrelerini özelleştirme
        calendarTable.setDefaultRenderer(Object.class, new CalendarCellRenderer()); 
        String[] columns = {"Saat", "Pzt", "Salı", "Çarş", "Perş", "Cuma"};
        calendarModel.setColumnIdentifiers(columns);

        // Takvim Paneli
        JButton showCalendarBtn = new JButton("Takvimimi Göster");
        JPanel calendarPanel = new JPanel(new BorderLayout());
        calendarPanel.setBorder(BorderFactory.createTitledBorder("Haftalık Takvim"));
        calendarPanel.add(new JScrollPane(calendarTable), BorderLayout.CENTER);
        calendarPanel.add(showCalendarBtn, BorderLayout.SOUTH);

        // Ana Panel Düzeni
        add(listScrollPane, BorderLayout.WEST);
        add(buttonPanel, BorderLayout.SOUTH);
        add(calendarPanel, BorderLayout.EAST);
        add(availabilityPanel, BorderLayout.CENTER);

        // Buton Eylemleri
        approveButton.addActionListener(e -> updateAppointmentStatus("approved"));
        rejectButton.addActionListener(e -> updateAppointmentStatus("rejected"));
        refreshButton.addActionListener(e -> loadRequests());
        suggestButton.addActionListener(e -> suggestNewTime());
        availabilityButton.addActionListener(e -> addAvailability());
        showCalendarBtn.addActionListener(e -> updateCalendarViewForInstructor());

        // Takvim hücrelerine tıklama olayları
        calendarTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int row = calendarTable.rowAtPoint(evt.getPoint());
                int col = calendarTable.columnAtPoint(evt.getPoint());

                if (row >= 0 && col >= 1) {
                    String selectedSlot = (String) calendarTable.getValueAt(row, 0);
                    String status = (String) calendarTable.getValueAt(row, col);
                    String date = LocalDate.now().plusDays(col - 1).toString();

                    if ("Kapalı".equals(status)) {
                        int confirm = JOptionPane.showConfirmDialog(null,
                                "Bu saate müsaitlik eklemek istiyor musunuz?\nTarih: " + date + "\nSaat: " + selectedSlot,
                                "Müsaitlik Ekle", JOptionPane.YES_NO_OPTION);

                        if (confirm == JOptionPane.YES_OPTION) {
                            insertAvailability(date, selectedSlot);
                        }
                    }
                }
            }
        });

        // Başlangıçta randevu taleplerini yükle ve takvimi göster
        loadRequests();
        setVisible(true);
    }

    // Yeni saat önerme metodu
    private void suggestNewTime() {
    String selectedRequest = requestList.getSelectedValue();
    if (selectedRequest == null || !requestIdMap.containsKey(selectedRequest)) {
        JOptionPane.showMessageDialog(this, "Lütfen bir randevu seçin.");
        return;
    }

    String suggestedTime = suggestTimeField.getText().trim();
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
    try {
        LocalTime.parse(suggestedTime, formatter);
    } catch (DateTimeParseException ex) {
        JOptionPane.showMessageDialog(this, "Lütfen geçerli bir saat girin! (örn: 14:20)", "Hata", JOptionPane.ERROR_MESSAGE);
        return;
    }

    try (Connection conn = DatabaseConnection.getConnection()) {
        int appointmentId = requestIdMap.get(selectedRequest);

        PreparedStatement stmt = conn.prepareStatement(
            "UPDATE appointments SET suggested_time = ?, status = 'suggested' WHERE id = ?");
        stmt.setString(1, suggestedTime);
        stmt.setInt(2, appointmentId);
        int updated = stmt.executeUpdate();

        if (updated > 0) {
            JOptionPane.showMessageDialog(this, "Yeni saat önerildi.");
            loadRequests(); // Listeyi yenilemek için
        } else {
            showError("Öneri işlemi başarısız.");
        }
    } catch (SQLException ex) {
        showError("Veritabanı hatası: " + ex.getMessage());
    }

    }

    // Randevu taleplerini yükleme metodu
    private void loadRequests() {
        requestListModel.clear();
        requestIdMap.clear();

        try (Connection conn = DatabaseConnection.getConnection()) {
            int instructorId = getUserId(conn, instructorUsername);

            PreparedStatement stmt = conn.prepareStatement(
                "SELECT a.id, u.username AS student_name, a.date, a.time_slot " +
                "FROM appointments a " +
                "JOIN users u ON a.student_id = u.id " +
                "WHERE a.instructor_id = ? AND a.status = 'pending'");
            stmt.setInt(1, instructorId);
            ResultSet rs = stmt.executeQuery();

            boolean hasResults = false;
            while (rs.next()) {
                hasResults = true;
                int id = rs.getInt("id");
                String display = String.format("%s - %s (%s)", rs.getString("student_name"), rs.getString("date"), rs.getString("time_slot"));
                requestListModel.addElement(display);
                requestIdMap.put(display, id);
            }

            if (!hasResults) {
                requestListModel.addElement("Bekleyen randevu talebi yok.");
            }

        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }

    // Randevu durumunu güncelleme metodu
    private void updateAppointmentStatus(String newStatus) {
        String selected = requestList.getSelectedValue();
        if (selected == null || !requestIdMap.containsKey(selected)) {
            showError("Lütfen bir randevu seçin.");
            return;
        }
        int selectedAppointmentId = requestIdMap.get(selected);

        try (Connection conn = DatabaseConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                "UPDATE appointments SET status = ? WHERE id = ?");
            stmt.setString(1, newStatus);
            stmt.setInt(2, selectedAppointmentId);

            int updated = stmt.executeUpdate();

            if (updated > 0) {
                JOptionPane.showMessageDialog(this, "Randevu " + newStatus + ".");
                loadRequests();
            } else {
                showError("Güncellenemedi.");
            }

        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }

    // Müsaitlik ekleme metodu
    private void addAvailability() {
        String date = dateField.getText().trim();
        String start = startTimeField.getText().trim();
        String end = endTimeField.getText().trim();

        if (date.isEmpty() || start.isEmpty() || end.isEmpty()) {
            showError("Lütfen tüm alanları doldurun.");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            int instructorId = getUserId(conn, instructorUsername);

            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO availability (instructor_id, date, start_time, end_time) VALUES (?, ?, ?, ?)" );
            stmt.setInt(1, instructorId);
            stmt.setString(2, date);
            stmt.setString(3, start);
            stmt.setString(4, end);

            int result = stmt.executeUpdate();
            if (result > 0) {
                JOptionPane.showMessageDialog(this, "Müsaitlik başarıyla eklendi.");
                dateField.setText("");
                startTimeField.setText("");
                endTimeField.setText("");
            } else {
                showError("Ekleme başarısız.");
            }

        } catch (SQLException e) {
            showError("SQL hatası: " + e.getMessage());
        }
    }

    // Saat dilimlerini 20 dakikalık dilimlere ayırma metodu
    private List<String> splitIntoSlots(String start, String end) {
        List<String> list = new ArrayList<>();
        try {
            String[] s = start.split(":");
            String[] e = end.split(":");

            int startMin = Integer.parseInt(s[0]) * 60 + Integer.parseInt(s[1]);
            int endMin = Integer.parseInt(e[0]) * 60 + Integer.parseInt(e[1]);

            for (int t = startMin; t + 20 <= endMin; t += 20) {
                int hour = t / 60;
                int min = t % 60;
                list.add(String.format("%02d:%02d", hour, min));
            }
        } catch (Exception ex) {
            showError("Saat dilimi ayrıştırılamadı.");
        }
        return list;
    }

    // Kullanıcı ID'sini veritabanından alma metodu
    private int getUserId(Connection conn, String username) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(
            "SELECT id FROM users WHERE username = ?");
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) return rs.getInt("id");
        throw new SQLException("Kullanıcı ID bulunamadı.");
    }

    // Hata mesajlarını gösteren yardımcı metot. Her seferinde tekrar yazmamak için
    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, "Hata: " + msg);
    }

    // Tüm saat dilimlerini 08:00 - 17:00 arası 20 dakikalık dilimlere ayırma metodu
    private ArrayList<String> generateFullSlots() {
        return new ArrayList<>(splitIntoSlots("08:00", "17:00"));
    }
    
    // Instructor için takvim görünümünü güncelleme metodu
    private void updateCalendarViewForInstructor() {
        calendarModel.setRowCount(0);
        String[] weekDays = new String[6];
        weekDays[0] = "Saat"; // ilk sütun
        
        LocalDate today = LocalDate.now();
        
        for (int i = 0; i < 5; i++) {
            LocalDate date = today.plusDays(i);
            String gun = date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, new Locale("tr"));
            String baslik = gun + " (" + date.format(DateTimeFormatter.ofPattern("dd MMM")) + ")";
            weekDays[i + 1] = baslik;
        }
        
        calendarModel.setColumnIdentifiers(weekDays);
        
    
        try (Connection conn = DatabaseConnection.getConnection()) {
            int instructorId = getUserId(conn, instructorUsername);
    
            Map<String, Map<String, String>> weeklyData = new HashMap<>();
            LocalDate startDate = LocalDate.now();
            List<String> days = new ArrayList<>();
    
            for (int i = 0; i < 5; i++) {
                LocalDate day = startDate.plusDays(i);
                String dateStr = day.toString();
                days.add(dateStr);
    
                Map<String, String> slotStatus = new HashMap<>();
    
                // Müsaitlikleri al
                PreparedStatement availStmt = conn.prepareStatement(
                    "SELECT start_time, end_time FROM availability WHERE instructor_id = ? AND date = ?");
                availStmt.setInt(1, instructorId);
                availStmt.setString(2, dateStr);
                ResultSet availRs = availStmt.executeQuery();
    
                List<String> slots = new ArrayList<>();
                while (availRs.next()) {
                    slots.addAll(splitIntoSlots(availRs.getString("start_time"), availRs.getString("end_time")));
                }
    
                // Randevular
                PreparedStatement appStmt = conn.prepareStatement(
                    "SELECT time_slot FROM appointments WHERE instructor_id = ? AND date = ?");
                appStmt.setInt(1, instructorId);
                appStmt.setString(2, dateStr);
                ResultSet appRs = appStmt.executeQuery();
    
                List<String> takenSlots = new ArrayList<>();
                while (appRs.next()) {
                    takenSlots.add(appRs.getString("time_slot"));
                }
    
                // Her slot için durum belirle
                ArrayList<String> allSlots = generateFullSlots();
                for (String slot : allSlots) {
                    String status;
                    if (takenSlots.contains(slot)) {
                        status = "Dolu";
                    } else if (slots.contains(slot)) {
                        status = "Boş";
                    } else {
                        status = "Kapalı";
                    }
                    slotStatus.put(slot, status);
                }
    
                weeklyData.put(dateStr, slotStatus);
            }
    
            // Tüm slotları sırala
            Set<String> allSlots = new TreeSet<>();
            for (Map<String, String> m : weeklyData.values()) {
                allSlots.addAll(m.keySet());
            }
    
            for (String slot : allSlots) {
                Object[] row = new Object[6];
                row[0] = slot;
                for (int i = 0; i < 5; i++) {
                    String d = days.get(i);
                    row[i + 1] = weeklyData.getOrDefault(d, Map.of()).getOrDefault(slot, "Kapalı");
                }
                calendarModel.addRow(row);
            }
    
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Takvim yüklenemedi: " + e.getMessage());
        }
    }
    

    // Müsaitlik ekleme metodu
    private void insertAvailability(String date, String timeSlot) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int instructorId = getUserId(conn, instructorUsername);
    
            // Aynı gün, aynı saat için daha önce kayıt var mı?
            PreparedStatement check = conn.prepareStatement(
                "SELECT * FROM availability WHERE instructor_id = ? AND date = ? AND start_time <= ? AND end_time > ?");
            check.setInt(1, instructorId);
            check.setString(2, date);
            check.setString(3, timeSlot);
            check.setString(4, timeSlot);
            ResultSet rs = check.executeQuery();
    
            if (rs.next()) {
                JOptionPane.showMessageDialog(this, "Bu saat zaten tanımlı.");
                return;
            }
    
            // 20 dakikalık slot için müsaitlik ekle
            PreparedStatement insert = conn.prepareStatement(
                "INSERT INTO availability (instructor_id, date, start_time, end_time) VALUES (?, ?, ?, ?)");
            insert.setInt(1, instructorId);
            insert.setString(2, date);
            insert.setString(3, timeSlot);
            insert.setString(4, addTwentyMinutes(timeSlot));
    
            int result = insert.executeUpdate();
            if (result > 0) {
                JOptionPane.showMessageDialog(this, "Müsaitlik eklendi!");
                updateCalendarViewForInstructor(); // takvimi yenile
            } else {
                showError("Kayıt başarısız.");
            }
    
        } catch (SQLException e) {
            showError("SQL hatası: " + e.getMessage());
        }
    }

    
    // Saat dilimine 20 dakika ekleme metodu
    private String addTwentyMinutes(String time) {
        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
    
        minute += 20;
        if (minute >= 60) {
            hour += 1;
            minute -= 60;
        }
    
        return String.format("%02d:%02d", hour, minute);
    }

    // Özel hücre render'ı için kullanılan override sınıf
    class CalendarCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {
    
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setForeground(Color.BLACK); // varsayılan
    
            // İlk sütun saat, renklendirme yapma
            if (column == 0) {
                c.setBackground(Color.WHITE);
                return c;
            }
    
            String status = String.valueOf(table.getValueAt(row, column));
            switch (status) {
                case "Boş":
                    c.setBackground(new Color(144, 238, 144)); // açık yeşil
                    break;
                case "Dolu":
                    c.setBackground(new Color(255, 99, 71)); // kırmızı
                    c.setForeground(Color.WHITE);
                    break;
                case "Senin":
                    c.setBackground(new Color(70, 130, 180)); // mavi
                    c.setForeground(Color.WHITE);
                    break;
                case "Kapalı":
                    c.setBackground(Color.LIGHT_GRAY);
                    break;
                default:
                    c.setBackground(Color.WHITE);
            }
    
            return c;
        }
    }

}