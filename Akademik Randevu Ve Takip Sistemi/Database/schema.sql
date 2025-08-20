-- Kullanıcılar tablosu (öğrenci ve öğretim üyesi ortak)
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL,
    role TEXT CHECK(role IN ('student', 'instructor')) NOT NULL
);

-- Öğretim üyesi müsaitlik saatleri
CREATE TABLE IF NOT EXISTS availability (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    instructor_id INTEGER NOT NULL,
    date TEXT NOT NULL, -- YYYY-MM-DD
    start_time TEXT NOT NULL, -- HH:MM
    end_time TEXT NOT NULL,   -- HH:MM
    FOREIGN KEY (instructor_id) REFERENCES users(id)
);

-- Randevu talepleri
CREATE TABLE IF NOT EXISTS appointments (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL,
    instructor_id INTEGER NOT NULL,
    date TEXT NOT NULL,
    time_slot TEXT NOT NULL, -- örn: 10:40
    status TEXT CHECK(status IN ('pending', 'approved', 'rejected', 'suggested')) DEFAULT 'pending',
    suggested_time TEXT,
    notified INTEGER DEFAULT 0,
    FOREIGN KEY (student_id) REFERENCES users(id),
    FOREIGN KEY (instructor_id) REFERENCES users(id)
);

-- Randevu geçmişi
CREATE TABLE IF NOT EXISTS appointment_history (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    appointment_id INTEGER NOT NULL,
    action TEXT CHECK(action IN ('created', 'approved', 'rejected')) NOT NULL,
    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (appointment_id) REFERENCES appointments(id)
);

/* ÖRNEK VERİLER Gerekirse silinebilir veya güncellenebilir. Dikkat Database'de zaten varsa hata verebilir. */
-- ÖĞRENCİ KAYITLARI
INSERT INTO users (username, password, role) VALUES 
('ogrenci1', '123', 'student'),
('ogrenci2', '123', 'student');

-- ÖĞRETİM ÜYESİ KAYITLARI
INSERT INTO users (username, password, role) VALUES 
('hoca1', '123', 'instructor'),
('hoca2', '123', 'instructor'),
('hoca3', '123', 'instructor');

-- MÜSAİTLİK TANIMLAMALARI (id'ler doğruysa: hoca1 = 3, hoca2 = 4, hoca3 = 5)
INSERT INTO availability (instructor_id, date, start_time, end_time) VALUES
(3, '2025-05-28', '09:00', '11:00'),
(3, '2025-05-29', '14:00', '16:00'),
(4, '2025-05-28', '10:00', '12:00'),
(5, '2025-05-30', '13:00', '15:00');

-- RANDEVU TALEPLERİ (id'ler doğruysa: ogrenci1 = 1, ogrenci2 = 2)
INSERT INTO appointments (student_id, instructor_id, date, time_slot, status) VALUES
(1, 3, '2025-05-28', '09:20', 'pending'),
(2, 3, '2025-05-29', '14:40', 'approved'),
(1, 4, '2025-05-28', '10:20', 'rejected'),
(2, 5, '2025-05-30', '13:20', 'pending');