# ASSESS INTERNSHIP USE CASE - BACKEND DOKÜMANTASYON

## 🎯 Sistem Akışı

```
┌─────────────────────────────────────────────────────────────────────┐
│                     ASSESS INTERNSHIP USE CASE                       │
└─────────────────────────────────────────────────────────────────────┘

FAZE 1: ÖĞRENCİ - BAŞVURU GÖNDERME
─────────────────────────────────────
1. Öğrenci Staj Raporunu ve Bilgileri Girer
   └─ API: POST /api/applications (multipart/form-data)
   └─ Endpoint: ApplicationController.createApplication()

2. Backend: Başvuru Kaydedilir
   └─ Service: ApplicationService.createApplication()
   └─ Status: "SUBMITTED"
   └─ Database: internship_applications tablosuna kayıt

3. Otomatik Assessment Oluşturulur ve Doğrulanır
   └─ API: Otomatik çağrı (ApplicationController'da)
   └─ Endpoint: AssessmentService.createAndValidateAssessment()
   └─ Database: assessments tablosuna kayıt
   └─ Status: "PENDING_REVIEW"


FAZE 2: RULE ENGINE - OTOMATİK DOĞRULAMA
─────────────────────────────────────────
Kural 1: MİNİMUM 20 ÇALIŞMA GÜNÜ
├─ Kontrol: startDate - endDate = 20+ gün (hafta sonları hariç)
├─ Başarı: ✅ Kural geçildi
└─ Başarısız: ❌ Hata: "Staj süresi minimum 20 çalışma günü olmalıdır."

Kural 2: 1. YILDA STAJ YOK
├─ Kontrol: Student.yearOfEnrollment 
├─ Başarı: ✅ Kural geçildi (2. yıl veya sonrası)
└─ Başarısız: ❌ Hata: "Birinci yılda staj yapılamaz."

Kural 3: %20 KATILIM KURALI
├─ Kontrol: Application.attendancePercentage >= 20%
├─ Başarı: ✅ Kural geçildi
└─ Başarısız: ❌ Hata: "Staj katılım oranı minimum %20 olmalıdır."

Kural 4: AYNI KURULUŞTA İKİ STAJ YOK
├─ Kontrol: Student + CompanyTaxId kombinasyonu
├─ Başarı: ✅ Kural geçildi
└─ Başarısız: ❌ Hata: "Aynı kuruluşta birden fazla staj yapılamaz."

Doğrulama Sonucu:
├─ TÜM KURALLAR GEÇTİ
│  └─ Assessment.status = "PENDING_REVIEW"
│  └─ Application.status = "AUTOMATICALLY_VALIDATED"
│  └─ Bildirim: Otomatik Doğrulama Başarılı
│
└─ BİR VEYA DAHA FAZLA KURAL BAŞARISIZ
   └─ Assessment.status = "PENDING_REVIEW"
   └─ Application.status = "VALIDATION_FAILED"
   └─ Validation Errors: Assessment.validationErrors (liste)
   └─ Bildirim: Doğrulama Başarısız (Hataları göster)


FAZE 3: KOORDİNATÖR - İNCELEME VE KARAR
─────────────────────────────────────────
1. Koordinatör: Gözden Geçirilmesi Gereken Başvuruları Listele
   └─ API: GET /api/assessments/pending-review
   └─ Endpoint: AssessmentController.getPendingAssessmentsForReview()
   └─ Filter: status = "PENDING_REVIEW" AND coordinator_id IS NULL

2. Koordinatör: Başvuruyu İnceleme
   ├─ Assessment Detaylarını Görüntüle:
   │  ├─ Öğrenci Bilgileri
   │  ├─ Staj Tarihleri
   │  ├─ Şirket Bilgileri
   │  ├─ Validation Errors (varsa)
   │  ├─ Staj Raporu PDF
   │  └─ Katılım Oranı
   │
   └─ Karar:

   A) ONAY KARAR
   ──────────────
   └─ API: PUT /api/assessments/{assessmentId}/approve
   └─ Endpoint: AssessmentController.approveAssessment()
   └─ Parametre: coordinatorComment
   
   Adımlar:
   1. Assessment.status = "APPROVED"
   2. Assessment.coordinatorId = Koordinatör ID
   3. Assessment.reviewedAt = LocalDateTime.now()
   4. Application.status = "APPROVED"
   5. Database'e Kayıt
   6. Bildirim Gönder: sendApprovalNotification()

   B) RED KARAR
   ──────────────
   └─ API: PUT /api/assessments/{assessmentId}/reject
   └─ Endpoint: AssessmentController.rejectAssessment()
   └─ Parametre: rejectionReason
   
   Adımlar:
   1. Assessment.status = "REJECTED"
   2. Assessment.coordinatorId = Koordinatör ID
   3. Assessment.reviewedAt = LocalDateTime.now()
   4. Assessment.coordinatorComment = Red Sebebi
   5. Application.status = "REJECTED"
   6. Database'e Kayıt
   7. Bildirim Gönder: sendRejectionNotification()


FAZE 4: BİLDİRİM - ÖĞRENCİYE HABER VERME
──────────────────────────────────────────

Bildirim Türleri:

📬 ONAY BİLDİRİMİ
─────────────────
Başlık: "Staj Başvurusu Onaylandı ✅"
İçerik: "Tebrikler! [ŞirketAdı] şirketindeki staj başvurunuz başarılı bir şekilde 
         onaylanmıştır. [Koordinatör Notu varsa göster]"
Tip: "APPROVED"
Bildirim: notifications tablosuna kayıt

📬 RED BİLDİRİMİ
────────────────
Başlık: "Staj Başvurusu Reddedildi ❌"
İçerik: "Maalesef [ŞirketAdı] şirketindeki staj başvurunuz reddedilmiştir.
         Red Nedeni: [Koordinatör Notu]
         Lütfen şartları karşıladıktan sonra tekrar başvuru yapınız."
Tip: "REJECTED"
Bildirim: notifications tablosuna kayıt

📬 DOĞRULAMA BAŞARIŞIZ BİLDİRİMİ
─────────────────────────────────
Başlık: "Staj Başvurusu - Otomatik Doğrulama Başarısız"
İçerik: "Başvurunuz otomatik doğrulamayı geçememiştir. Lütfen aşağıdaki hataları düzeltiniz:
         [Hata Listesi]
         Koordinatör tarafından manuel olarak incelenmek üzere kuyrukta beklenmektedir."
Tip: "PENDING"
Bildirim: notifications tablosuna kayıt

Öğrenci: Bildirimleri Okuma
└─ API: GET /api/notifications/user/{userId}
└─ API: GET /api/notifications/user/{userId}/unread
└─ API: PUT /api/notifications/{notificationId}/read


┌─────────────────────────────────────────────────────────────────────┐
│                          DATABASE ŞEMASI                             │
└─────────────────────────────────────────────────────────────────────┘

ASSESSMENTS Tablosu
────────────────────
- assessment_id (PK)
- application_id (FK) → internship_applications
- coordinator_id (FK) → coordinators
- status (PENDING_REVIEW / APPROVED / REJECTED)
- working_days (Hesaplanan çalışma günü)
- attendance_percentage (Katılım yüzdesi)
- validation_errors (List - Doğrulama hataları)
- coordinator_comment (Koordinatör notu)
- created_at (Assessment oluşturma tarihi)
- reviewed_at (Koordinatör inceleme tarihi)
- is_automatically_validated (Otomatik doğrulama başarılı mı?)

NOTIFICATIONS Tablosu
──────────────────────
- notification_id (PK)
- user_id (FK) → users (recipient)
- title (Bildirim başlığı)
- message (Bildirim mesajı)
- notification_type (APPROVED / REJECTED / PENDING)
- is_read (Okundu mu?)
- created_at (Bildirim oluşturma tarihi)
- assessment_id (FK) → assessments


┌─────────────────────────────────────────────────────────────────────┐
│                      API ENDPOINT'LERİ ÖZET                          │
└─────────────────────────────────────────────────────────────────────┘

ASSESSMENT ENDPOINTS
═══════════════════

1️⃣ ASSESSMENT OLUŞTUR VE DOĞRULA
   POST /api/assessments/create/{applicationId}
   Yanıt: {
     "message": "Başvuru otomatik doğrulamayı geçti/geçemedi",
     "assessment": { AssessmentResponse },
     "status": "APPROVED" / "VALIDATION_FAILED",
     "errors": [array]  // VALIDATION_FAILED ise hata listesi
   }

2️⃣ PENDİNG ASSESSMENT'LARI LISTELE (KOORDİNATÖR)
   GET /api/assessments/pending-review
   Yanıt: {
     "total": 5,
     "assessments": [AssessmentResponse array]
   }

3️⃣ ASSESSMENT'I ONAYLA (KOORDİNATÖR)
   PUT /api/assessments/{assessmentId}/approve?coordinatorId=1
   Body: {
     "coordinatorComment": "Şartları tamamen karşılamaktadır"
   }
   Yanıt: {
     "message": "Başvuru başarıyla onaylanmıştır. Öğrenciye bildirim gönderilmiştir.",
     "assessment": { AssessmentResponse }
   }

4️⃣ ASSESSMENT'I REDDET (KOORDİNATÖR)
   PUT /api/assessments/{assessmentId}/reject?coordinatorId=1
   Body: {
     "coordinatorComment": "Katılım oranı %20'nin altında"
   }
   Yanıt: {
     "message": "Başvuru reddedilmiştir. Öğrenciye bildirim gönderilmiştir.",
     "assessment": { AssessmentResponse }
   }

5️⃣ ÖĞRENCİNİN ASSESSMENT'LARINI GÖRÜNTÜLE
   GET /api/assessments/student/{studentId}
   Yanıt: [ AssessmentResponse array ]


NOTIFICATION ENDPOINTS
══════════════════════

1️⃣ KULLANICININ TÜM BİLDİRİMLERİNİ GETIR
   GET /api/notifications/user/{userId}
   Yanıt: [ NotificationResponse array ]

2️⃣ OKUNMAMIŞ BİLDİRİMLERİ GETIR
   GET /api/notifications/user/{userId}/unread
   Yanıt: [ NotificationResponse array ]

3️⃣ BİLDİRİMİ OKU
   PUT /api/notifications/{notificationId}/read
   Yanıt: {
     "message": "Bildirim okundu",
     "notification": { NotificationResponse }
   }


┌─────────────────────────────────────────────────────────────────────┐
│                    ÖRNEK API ÇAĞRISI SIRALAMASI                      │
└─────────────────────────────────────────────────────────────────────┘

1. ÖĞRENCİ: Başvuru Gönder
   POST /api/applications
   Body: multipart/form-data { studentId, companyName, startDate, endDate, pdf, ... }
   
2. [OTOMATİK] Assessment Oluştur
   POST /api/assessments/create/{applicationId}
   ↓
   Rule Engine Doğrulaması
   ↓
   Assessment Veritabanına Kayıt
   ↓
   Bildirim Gönder

3. KOORDİNATÖR: Bekleyen Başvuruları Getir
   GET /api/assessments/pending-review

4. KOORDİNATÖR: Başvuruyu Onayla/Reddet
   PUT /api/assessments/{assessmentId}/approve    (BAŞARILI)
   ↓
   Öğrenciye Onay Bildirimi Gönder
   
   VEYA
   
   PUT /api/assessments/{assessmentId}/reject     (BAŞARISIZ)
   ↓
   Öğrenciye Red Bildirimi Gönder

5. ÖĞRENCİ: Bildirimlerini Kontrol Et
   GET /api/notifications/user/{userId}
   GET /api/notifications/user/{userId}/unread

6. ÖĞRENCİ: Bildirimi Oku
   PUT /api/notifications/{notificationId}/read


┌─────────────────────────────────────────────────────────────────────┐
│                      HATA ÇÖZÜMÜ                                     │
└─────────────────────────────────────────────────────────────────────┘

Sorun: "Staj süresi minimum 20 çalışma günü olmalıdır."
Çözüm: 
- Staj başlangıç tarihini erkene al
- Staj bitiş tarihini geç koy
- En az 4 hafta (28 takvim günü) staj yap

Sorun: "Birinci yılda staj yapılamaz."
Çözüm:
- Staj 2. yıl veya sonrası yapılabilir
- Kayıt tarihinden sonra en az 1 yıl geçmesi gerekir

Sorun: "Staj katılım oranı minimum %20 olmalıdır."
Çözüm:
- Staj boyunca en az %20 oranında katıl
- Resepsiyon/rapor yazma günlerine katılım say

Sorun: "Aynı kuruluşta birden fazla staj yapılamaz."
Çözüm:
- Farklı bir şirkete başvur
- Önceki staj başvurusu reddedilmişse, başka şirkete git

