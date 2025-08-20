package main.ui;

import main.db.DatabaseConnection;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.MaskFormatter;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.List;

public class StudentPanel extends JFrame {

    // 08:00 ile 17:00 arasında 20 dakikalık zaman dilimlerini oluşturan metod
    private ArrayList<String> generateFullSlots() {
        return splitIntoSlots("08:00", "17:00");
    }

    private String studentUsername; // Öğrenci kullanıcı adı

    // Öğretim üyesi seçimi, tarih ve saat alanları
    private JComboBox<String> instructorBox;
    private JTextField dateField;
    private JComboBox<String> timeSlotBox;

    private JTextArea appointmentsArea; // Tüm randevuların gösterileceği alan

    // Randevu listesi ve iptal butonu
    private DefaultListModel<String> appointmentListModel;
    private JList<String> appointmentList;
    private JButton cancelButton;
    private HashMap<String, Integer> appointmentIdMap = new HashMap<>();

    // Takvim görünümü için tablo
    private JTable calendarTable;
    private DefaultTableModel calendarModel;

    // Önerilen saatler için liste ve butonlar
    private DefaultListModel<String> suggestedListModel;
    private JList<String> suggestedList;
    private Map<String, Integer> suggestedIdMap;
    private JButton acceptButton, declineButton;

    public StudentPanel(String studentUsername) {
        this.studentUsername = studentUsername;

        setTitle("Öğrenci Paneli");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Üst başlık
        JLabel header = new JLabel("Akademik Randevu ve Takip Sistemi - Öğrenci Paneli", SwingConstants.CENTER);
        header.setFont(new Font("Arial", Font.BOLD, 18));
        add(header, BorderLayout.NORTH);

        // Sol panel (Randevu talep alanı)
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new GridLayout(9, 1, 5, 5));
        formPanel.setBorder(BorderFactory.createTitledBorder("Yeni Randevu Talebi"));
        instructorBox = new JComboBox<>();
        
        // Tarih alanı için JFormattedTextField kullanarak maskeleme
        MaskFormatter dateMask = null;
        try {
            dateMask = new MaskFormatter("####-##-##");
            dateMask.setPlaceholderCharacter('_');
        } catch (java.text.ParseException e) {
            e.printStackTrace();
        }

        dateField = new JFormattedTextField(dateMask);
        timeSlotBox = new JComboBox<>();
        
        JButton fetchSlotsButton = new JButton("Uygun Saatleri Getir");
        JButton requestButton = new JButton("Randevu Talep Et");
        JButton viewButton = new JButton("Randevularımı Gör");

        // Alanları panele sırayla ekleme
        formPanel.add(new JLabel("Öğretim Üyesi Seç:"));
        formPanel.add(instructorBox);
        formPanel.add(new JLabel("Tarih (YYYY-MM-DD):"));
        formPanel.add(dateField);
        formPanel.add(fetchSlotsButton);
        formPanel.add(new JLabel("Saat Seç:"));
        formPanel.add(timeSlotBox);
        formPanel.add(requestButton);
        formPanel.add(viewButton);

        // Orta panel (Randevu geçmişi ve iptal)
        JPanel appointmentPanel = new JPanel(new BorderLayout(5, 5));
        appointmentPanel.setBorder(BorderFactory.createTitledBorder("Randevularım"));

        appointmentsArea = new JTextArea();
        appointmentsArea.setEditable(false);
        appointmentListModel = new DefaultListModel<>();
        appointmentList = new JList<>(appointmentListModel);
        cancelButton = new JButton("Seçili Randevuyu İptal Et");

        appointmentPanel.add(new JScrollPane(appointmentsArea), BorderLayout.NORTH);
        appointmentPanel.add(new JScrollPane(appointmentList), BorderLayout.CENTER);
        appointmentPanel.add(cancelButton, BorderLayout.SOUTH);

        // Sağ panel Takvim görünümü
        JPanel calendarPanel = new JPanel(new BorderLayout());
        calendarPanel.setBorder(BorderFactory.createTitledBorder("Takvim Görünümü"));

        String[] columns = { "Saat", "Durum" };
        calendarModel = new DefaultTableModel(columns, 0);
        calendarTable = new JTable(calendarModel) {
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        calendarTable.setDefaultRenderer(Object.class, new CalendarCellRenderer());
        JButton loadWeekBtn = new JButton("Haftalık Takvimi Göster");

        calendarPanel.add(new JScrollPane(calendarTable), BorderLayout.CENTER);
        calendarPanel.add(loadWeekBtn, BorderLayout.SOUTH);

        // Alt panel öneri saat kısmı
        JPanel suggestionPanel = new JPanel(new BorderLayout(5, 5));
        suggestionPanel.setBorder(BorderFactory.createTitledBorder("Önerilen Yeni Saatler"));

        suggestedListModel = new DefaultListModel<>();
        suggestedList = new JList<>(suggestedListModel);
        suggestedList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestedIdMap = new HashMap<>();

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        acceptButton = new JButton("Kabul Et");
        declineButton = new JButton("Reddet");
        buttonPanel.add(acceptButton);
        buttonPanel.add(declineButton);

        suggestionPanel.add(new JScrollPane(suggestedList), BorderLayout.CENTER);
        suggestionPanel.add(buttonPanel, BorderLayout.SOUTH);

        // Orta paneli ve alt paneli birleştirme
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        centerPanel.add(formPanel);
        centerPanel.add(appointmentPanel);

        // Takvim ve öneri kutusunu alta ekleme
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        bottomPanel.add(calendarPanel, BorderLayout.CENTER);
        bottomPanel.add(suggestionPanel, BorderLayout.EAST);

        add(centerPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // Buton işlevleri
        fetchSlotsButton.addActionListener(e -> fetchAvailableSlots());
        requestButton.addActionListener(e -> createAppointment());
        viewButton.addActionListener(e -> showAppointments());
        cancelButton.addActionListener(e -> cancelAppointment());
        loadWeekBtn.addActionListener(e -> loadWeeklyCalendar(false));
        acceptButton.addActionListener(e -> respondToSuggestion("approved"));
        declineButton.addActionListener(e -> respondToSuggestion("rejected"));

        // Başlangıçta randevuları ve önerileri yükle
        loadInstructors();
        loadSuggestedAppointments();

        setSize(1000, 750); // pencere boyutu
        setResizable(true);
        setLocationRelativeTo(null); // ortala
        setVisible(true);

        checkNotifications(); // Bildirimleri kontrol et
    }

    // Öğrenci paneli açıldığında önerilen randevuları yükleyen metod
    private void loadSuggestedAppointments() {
        suggestedListModel.clear();
        suggestedIdMap.clear();
        try (Connection conn = DatabaseConnection.getConnection()) {
            int studentId = getUserId(conn, studentUsername);
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT id, date, COALESCE(suggested_time, time_slot) AS shown_time FROM appointments WHERE student_id = ? AND status = 'suggested'");
            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("id");
                String line = String.format("%s - %s (Yeni Saat)", rs.getString("date"), rs.getString("shown_time"));
                suggestedListModel.addElement(line);
                suggestedIdMap.put(line, id);
            }
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }

    // Bildirimleri kontrol eden metod
    private void checkNotifications() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int studentId = getUserId(conn, studentUsername);
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT id, date, time_slot, status FROM appointments " +
                "WHERE student_id = ? AND notified = 0 AND status IN ('approved', 'rejected')");
            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();
    
            while (rs.next()) {
                int id = rs.getInt("id");
                String date = rs.getString("date");
                String time = rs.getString("time_slot");
                String status = rs.getString("status");
    
                String message;
                if ("approved".equals(status)) {
                    message = String.format("Randevunuz ONAYLANDI\nTarih: %s\nSaat: %s", date, time);
                } else {
                    message = String.format("Randevunuz REDDEDİLDİ\nTarih: %s\nSaat: %s", date, time);
                }
    
                JOptionPane.showMessageDialog(this, message, "Yeni Bildirim", JOptionPane.INFORMATION_MESSAGE);
    
                PreparedStatement updateStmt = conn.prepareStatement(
                    "UPDATE appointments SET notified = 1 WHERE id = ?");
                updateStmt.setInt(1, id);
                updateStmt.executeUpdate();
            }
        } catch (SQLException e) {
            showError("Bildirim kontrolü başarısız: " + e.getMessage());
        }
    }
    
    // Önerilen randevu saatlerine onay veya red verme metodu
    private void respondToSuggestion(String status) {
        String selected = suggestedList.getSelectedValue();
        if (selected == null || !suggestedIdMap.containsKey(selected)) {
            showError("Lütfen bir öneri seçin.");
            return;
        }
        int appointmentId = suggestedIdMap.get(selected);
        try (Connection conn = DatabaseConnection.getConnection()) {
            PreparedStatement stmt;
            if (status.equals("approved")) {
                stmt = conn.prepareStatement(
                    "UPDATE appointments SET status = ?, time_slot = suggested_time WHERE id = ?");
            } else {
                stmt = conn.prepareStatement(
                    "UPDATE appointments SET status = ? WHERE id = ?");
            }            
            stmt.setString(1, status);
            stmt.setInt(2, appointmentId);
            int updated = stmt.executeUpdate();
            if (updated > 0) {
                JOptionPane.showMessageDialog(this, status.equals("approved") ? "Randevu onaylandı." : "Randevu reddedildi.");
                loadSuggestedAppointments();
            } else {
                showError("Güncelleme başarısız oldu.");
            }
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }

    // Öğretim üyelerini yüklemek için
    private void loadInstructors() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT username FROM users WHERE role = 'instructor'")) {
            while (rs.next()) {
                instructorBox.addItem(rs.getString("username"));
            }
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }

    // Müsait saatleri getirmek için
    private void fetchAvailableSlots() {
        String selectedInstructor = (String) instructorBox.getSelectedItem();
        String selectedDate = dateField.getText().trim();
        if (selectedInstructor == null || selectedDate.isEmpty() || selectedDate.contains("_")) {
            showError("Lütfen geçerli bir tarih giriniz.");
            return;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT);
        try {
            LocalDate parsedDate = LocalDate.parse(selectedDate, formatter);
            if (parsedDate.isBefore(LocalDate.now())) {
                showError("Geçmiş bir tarih için saat alınamaz.");
                return;
            }
        } catch (Exception ex) {
            showError("Geçerli formatta tarih girin! (örn: 2025-05-27)");
            return;
        }

        timeSlotBox.removeAllItems();
    
        if (selectedInstructor == null || selectedDate.isEmpty()) {
            showError("Lütfen tarih ve öğretim üyesi seçiniz.");
            return;
        }
    
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Instructor ID al
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT id FROM users WHERE username = ?");
            stmt.setString(1, selectedInstructor);
            ResultSet rs = stmt.executeQuery();
            if (!rs.next()) {
                showError("Hoca bulunamadı.");
                return;
            }
            int instructorId = rs.getInt("id");
            System.out.println("Instructor ID: " + instructorId);
    
            // Müsait saatleri al
            PreparedStatement availStmt = conn.prepareStatement(
                "SELECT start_time, end_time FROM availability WHERE instructor_id = ? AND date = ?");
            availStmt.setInt(1, instructorId);
            availStmt.setString(2, selectedDate);
            ResultSet availRs = availStmt.executeQuery();
    
            ArrayList<String> slots = new ArrayList<>();
    
            System.out.println("Saat dilimleri:");
            while (availRs.next()) {
                String start = availRs.getString("start_time");
                String end = availRs.getString("end_time");
                System.out.println("Müsaitlik: " + start + " - " + end);
    
                ArrayList<String> split = splitIntoSlots(start, end);
                for (String s : split) {
                    System.out.println("Slot: " + s);
                }
    
                slots.addAll(split);
            }
    
            // Daha önce alınmış saatleri çıkar
            PreparedStatement takenStmt = conn.prepareStatement(
                "SELECT time_slot FROM appointments WHERE instructor_id = ? AND date = ?");
            takenStmt.setInt(1, instructorId);
            takenStmt.setString(2, selectedDate);
            ResultSet takenRs = takenStmt.executeQuery();
    
            ArrayList<String> taken = new ArrayList<>();
            while (takenRs.next()) {
                taken.add(takenRs.getString("time_slot"));
            }
    
            Collections.sort(slots);

            boolean slotEklendi = false;
            for (String slot : slots) {
                if (!taken.contains(slot)) {
                    timeSlotBox.addItem(slot);
                    slotEklendi = true;
                }
            }
    
            if (!slotEklendi) {
                showError("Bu tarih için müsait saat bulunamadı.");
            }
    
        } catch (SQLException e) {
            showError("SQL hatası: " + e.getMessage());
        }

        updateCalendarView(); // Takvimi güncelle
        loadWeeklyCalendar(true); // Haftalık takvimi de güncelle
    } 

    // Saat dilimlerini 20 dakikalık aralıklarla ayırmak için
    private ArrayList<String> splitIntoSlots(String start, String end) {
        ArrayList<String> list = new ArrayList<>();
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
    
    // Randevu talebi oluşturmak için
    private void createAppointment() {
        String instructor = (String) instructorBox.getSelectedItem();
        String date = dateField.getText().trim();
        String timeSlot = (String) timeSlotBox.getSelectedItem();
        
        if (instructor == null || date.isEmpty() || date.contains("_") || timeSlot == null) {
            showError("Lütfen geçerli bir tarih ve saat girin.");
            return;
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT);
        
        try {
            LocalDate parsedDate = LocalDate.parse(date, formatter);
            if (parsedDate.isBefore(LocalDate.now())) {
                showError("Geçmiş bir tarih seçemezsiniz.");
                return;
            }
        } catch (Exception ex) {
            showError("Geçerli bir tarih girin! (örn: 2025-05-27)");
            return;
        }
        
        try (Connection conn = DatabaseConnection.getConnection()) {
            int studentId = getUserId(conn, studentUsername);
            int instructorId = getUserId(conn, instructor);
    
            // Randevu çakışma kontrolü için
            PreparedStatement checkStmt = conn.prepareStatement(
                "SELECT COUNT(*) FROM appointments WHERE instructor_id = ? AND date = ? AND time_slot = ?");
            checkStmt.setInt(1, instructorId);
            checkStmt.setString(2, date);
            checkStmt.setString(3, timeSlot);
            ResultSet checkRs = checkStmt.executeQuery();
            if (checkRs.next() && checkRs.getInt(1) > 0) {
                showError("Bu saat için zaten randevu alınmış.");
                return;
            }
    
            // Yeni randevu oluşturmak için
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO appointments (student_id, instructor_id, date, time_slot) VALUES (?, ?, ?, ?)");
            stmt.setInt(1, studentId);
            stmt.setInt(2, instructorId);
            stmt.setString(3, date);
            stmt.setString(4, timeSlot);
    
            stmt.executeUpdate();
            JOptionPane.showMessageDialog(this, "Randevu talebi gönderildi.");
    
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }
    
    // Randevuları göstermek için kullanılan metod
    private void showAppointments() {
        appointmentListModel.clear();
        appointmentIdMap.clear();
        try (Connection conn = DatabaseConnection.getConnection()) {
            int studentId = getUserId(conn, studentUsername);
    
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT id, date, time_slot, status FROM appointments WHERE student_id = ?");
            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();
    
            while (rs.next()) {
                int id = rs.getInt("id");
                String line = String.format("%s - %s (%s)", rs.getString("date"),
                        rs.getString("time_slot"), rs.getString("status"));
                appointmentListModel.addElement(line);
                appointmentIdMap.put(line, id); // bu metne karşılık gelen ID'yi sakla
            }
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }
    

    // Kullanıcı ID'sini veritabanından almak için
    private int getUserId(Connection conn, String username) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(
            "SELECT id FROM users WHERE username = ?");
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) return rs.getInt("id");
        throw new SQLException("Kullanıcı ID bulunamadı.");
    }

    // Hata mesajlarını göstermek için
    private void showError(String msg) {
        JOptionPane.showMessageDialog(this,msg);
    }

    // Randevu iptali için kullanılan metod
    private void cancelAppointment() {
        String selected = appointmentList.getSelectedValue();
        if (selected == null) {
            showError("Lütfen iptal etmek istediğiniz randevuyu seçin.");
            return;
        }
    
        int appointmentId = appointmentIdMap.get(selected);
    
        try (Connection conn = DatabaseConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(
                "DELETE FROM appointments WHERE id = ?");
            stmt.setInt(1, appointmentId);
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                JOptionPane.showMessageDialog(this, "Randevu iptal edildi.");
                showAppointments(); // listeyi güncelle
            } else {
                showError("İptal işlemi başarısız.");
            }
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }
    
    // Takvim görünümünü güncelleyen metod
    private void updateCalendarView() {
        calendarModel.setRowCount(0);
        String selectedInstructor = (String) instructorBox.getSelectedItem();
        String selectedDate = dateField.getText();
    
        if (selectedInstructor == null || selectedDate.isEmpty()) return;
    
        try (Connection conn = DatabaseConnection.getConnection()) {
            int studentId = getUserId(conn, studentUsername);
            int instructorId = getUserId(conn, selectedInstructor);
    
            // Mevcut randevular
            PreparedStatement takenStmt = conn.prepareStatement(
                "SELECT time_slot, student_id FROM appointments WHERE instructor_id = ? AND date = ? AND status = 'approved'");
            takenStmt.setInt(1, instructorId);
            takenStmt.setString(2, selectedDate);
            ResultSet takenRs = takenStmt.executeQuery();
    
            Map<String, String> slotStatus = new HashMap<>();
            while (takenRs.next()) {
                String slot = takenRs.getString("time_slot");
                int sid = takenRs.getInt("student_id");
                if (sid == studentId) {
                    slotStatus.put(slot, "Senin");
                } else {
                    slotStatus.put(slot, "Dolu");
                }
            }
    
            // Müsait saatleri al
            PreparedStatement availStmt = conn.prepareStatement(
                "SELECT start_time, end_time FROM availability WHERE instructor_id = ? AND date = ?");
            availStmt.setInt(1, instructorId);
            availStmt.setString(2, selectedDate);
            ResultSet availRs = availStmt.executeQuery();
    
            List<String> slots = new ArrayList<>();
            while (availRs.next()) {
                slots.addAll(splitIntoSlots(availRs.getString("start_time"), availRs.getString("end_time")));
            }
    
            // Tüm saatleri kontrol etmek için
            ArrayList<String> allPossibleSlots = generateFullSlots();
    
            for (String hour : allPossibleSlots) {
                String status;
                if (slotStatus.containsKey(hour)) {
                    status = slotStatus.get(hour); // Senin / Dolu
                } else if (slots.contains(hour)) {
                    status = "Boş";
                } else {
                    status = "Kapalı";
                }
                calendarModel.addRow(new Object[]{hour, status});
            }
    
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }
    
    

    private void loadWeeklyCalendar(boolean useDateField) {
        calendarModel.setRowCount(0); // tabloyu temizle

        LocalDate startDate;
    
        if (useDateField) {
            String selectedDate = dateField.getText().trim();
            if (selectedDate.isEmpty() || selectedDate.contains("_")) {
                showError("Lütfen geçerli bir tarih giriniz (örn: 2025-05-28)");
                return;
            }
            try {
                startDate = LocalDate.parse(selectedDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            } catch (Exception e) {
                showError("Tarih biçimi geçersiz.");
                return;
            }
        } else {
            startDate = LocalDate.now(); // bugünün tarihi
        }
    
        List<String> days = new ArrayList<>();
        Map<String, Map<String, String>> weeklyData = new HashMap<>();
    
        for (int i = 0; i < 5; i++) {
            LocalDate day = startDate.plusDays(i);
            String dateStr = day.toString();
            days.add(dateStr);
    
            Map<String, String> statusPerSlot = new HashMap<>();
    
            try (Connection conn = DatabaseConnection.getConnection()) {
                int studentId = getUserId(conn, studentUsername);
                String selectedInstructor = (String) instructorBox.getSelectedItem();
                if (selectedInstructor == null) return;
                int instructorId = getUserId(conn, selectedInstructor);
    
                // 1. müsait saatler(availability)
                PreparedStatement availStmt = conn.prepareStatement(
                    "SELECT start_time, end_time FROM availability WHERE instructor_id = ? AND date = ?");
                availStmt.setInt(1, instructorId);
                availStmt.setString(2, dateStr);
                ResultSet availRs = availStmt.executeQuery();
    
                List<String> slots = new ArrayList<>();
                while (availRs.next()) {
                    slots.addAll(splitIntoSlots(availRs.getString("start_time"), availRs.getString("end_time")));
                }
    
                // 2. alınmış randevular(appointments)
                PreparedStatement takenStmt = conn.prepareStatement(
                    "SELECT time_slot, student_id FROM appointments WHERE instructor_id = ? AND date = ? AND status = 'approved'");
                takenStmt.setInt(1, instructorId);
                takenStmt.setString(2, dateStr);
                ResultSet takenRs = takenStmt.executeQuery();
    
                Map<String, String> taken = new HashMap<>();
                while (takenRs.next()) {
                    String slot = takenRs.getString("time_slot");
                    int sid = takenRs.getInt("student_id");
                    taken.put(slot, sid == studentId ? "Senin" : "Dolu");
                }
    
                // 3. tüm saat dilimlerini kontrol et(generateFullSlots)
                ArrayList<String> allPossibleSlots = generateFullSlots();
                for (String slot : allPossibleSlots) {
                    String status;
                    if (taken.containsKey(slot)) {
                        status = taken.get(slot); // Senin / Dolu
                    } else if (slots.contains(slot)) {
                        status = "Boş";
                    } else {
                        status = "Kapalı";
                    }
                    statusPerSlot.put(slot, status);
                }
    
                weeklyData.put(dateStr, statusPerSlot);
    
            } catch (SQLException e) {
                showError(e.getMessage());
            }
        }
    
        // Haftanın günlerini başlık olarak ayarla ve tabloyu oluştur
        String[] weekDays = new String[6];
        weekDays[0] = "Saat";
        for (int i = 0; i < 5; i++) {
            LocalDate d = startDate.plusDays(i);
            String gun = d.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, new java.util.Locale("tr"));
            String baslik = gun + " (" + d.format(DateTimeFormatter.ofPattern("dd MMM")) + ")";
            weekDays[i + 1] = baslik;
        }
    
        calendarModel.setColumnIdentifiers(weekDays); // sütun başlıklarını ayarla
    
        //  Verileri satır satır ekle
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
    }
     


    // Takvim hücrelerini renklendirmek,ayarlamak ve göstermek için override edilmiş sınıf 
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
                    c.setBackground(new Color(255, 99, 71)); // kırmızımsı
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