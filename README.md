# Ignite Science Academy — Android App v2.0

Complete offline-first Android Academy Management System built with **Kotlin**, **Jetpack Compose (Material Design 3)**, **Room Database**, **DataStore Preferences**, **Navigation Compose**, and **Native Android PDF Generation**.

## Key Features
- **Security**: Salted PBKDF2-HMAC-SHA256 admin PIN/password protection, automatic session timeout, change password, and extensible multi-role architecture (`ADMIN`, `TEACHER`, `ACCOUNTANT`).
- **Smart Dashboard**: Live Room-backed statistics (total & active students, today's attendance, monthly fee collection & pending dues, recent admissions, upcoming tests, top performers, latest notices).
- **Student Management & Profiles**: Full CRUD, photo capture/gallery import, search by name/father name/roll number, class filter, sorting, and individual profiles with attendance history, fee ledger, exam results, and performance charts.
- **Smart Attendance**: Daily class-wise Present/Absent/Leave marking with duplicate-entry protection (`UNIQUE(studentId, date)`), monthly calendar view, and attendance percentages.
- **Fee Management & PDF Receipts**: Monthly fee setup, partial payments, auto-calculated remaining balance, search, collection/outstanding reports, branded PDF receipts (`PdfDocument`), and WhatsApp reminders with explicit admin confirmation.
- **Examinations & Result Analytics**: Exam & subject creation, marks entry, automatic totals, percentages, grades, class positions, individual result cards, class reports, and Compose Canvas performance analytics.
- **Timetable & Digital Notice Board**: Full weekly class-wise timetable CRUD and categorized notice board.
- **PDF Reports & JSON Backup/Restore**: Exportable branded PDFs for all 8 report types and full offline JSON database + preferences backup & restore with overwrite confirmation.
- **Bilingual UI**: Instant English & Urdu (`RTL`) layout switching plus Light & Dark themes.

## Automated APK Build via GitHub Actions
1. Push this directory as the root of a GitHub repository (branch `main`).
2. GitHub Actions workflow `.github/workflows/build-apk.yml` runs automatically on push or via **Actions -> Build Ignite Science Academy APK -> Run workflow**.
3. Download the compiled `ignite-science-academy-v2.0-debug-apk` artifact (`app-debug.apk`).
