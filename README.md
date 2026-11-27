# Cashflow (Catatan Keuangan) - Praktikum P6 PBO 2026

Spring Boot 4.1.2 + Vaadin 25.3.4 + JDBC PostgreSQL + Clean Architecture + integrasi AI (OpenAI-compatible).

## 1. Ganti placeholder username (WAJIB, sekali saja)

Proyek ini memakai placeholder `ifs25016`. Jalankan dari folder proyek:

```
python rename.py ifs18005        # ganti dengan username Anda
```

Lalu ganti nama folder proyek menjadi `<username>-p6-pbo2026-springboot-cashflow`.
Hasilnya: package `org.delcom.<username>springbootcashflow`, artifact `<username>-p6-pbo2026-springboot-cashflow`.

## 2. Maven Wrapper

Zip ini belum memuat `mvnw` / `mvnw.cmd` / `.mvn/`. Salin dari proyek Todo List latihan
(atau dari proyek hasil Spring Initializr), atau jalankan `mvn wrapper:wrapper`.

## 3. Menjalankan

```
CREATE DATABASE pbo2026_cashflow;       -- wajib ada sebelum run
```

Sesuaikan `.env` (DB_*, ROOT_*, OPENAI_*), lalu:

```
.\mvnw.cmd spring-boot:run              # development
.\mvnw.cmd clean package -Pproduction   # build JAR (profil production wajib)
java -jar target\<username>-p6-pbo2026-springboot-cashflow-0.0.1-SNAPSHOT.jar
.\mvnw.cmd clean verify                 # tes + Jacoco
```

Buka http://localhost:8080, login admin dengan ROOT_USERNAME / ROOT_PASSWORD.
`.env` TIDAK boleh di-commit (sudah ada di `.gitignore`); `.env.example` tetap di-track.

## 4. Struktur (dependency mengarah ke dalam)

```
domain/      entity, exception, PasswordHasher, port (IRepository, ITransactionRepository, IUserRepository, IFinanceAiService)
usecase/     AuthUseCase, FinanceUseCase, FinanceAiUseCase, UserUseCase   (tanpa Vaadin)
adapter/     repository (InMemory + JDBC + SchemaInitializer), ai (OpenAI + InMemory stub), storage, presenter
framework/   auth/AuthSession, view/* (Vaadin)
config/      AppConfig  (composition root)
```

## 5. Catatan

- Jacoco `haltOnFailure` di `pom.xml` diset `false` supaya build tidak gagal selagi Anda menambah tes.
  Ubah ke `true` bila target 100% sudah tercapai (view dan auth dikecualikan).
- Cookie `cashflow_uid` ditandatangani HMAC-SHA256. Isi `COOKIE_SECRET` di `.env` untuk deployment.
- Parser JSON untuk balasan AI ditulis sendiri (`adapter/ai/Json.java`) agar tidak bergantung versi Jackson.
- Ini kerangka kerja lengkap sebagai bahan belajar/pembanding. Pahami tiap layer dan sesuaikan sendiri;
  ketentuan modul melarang menyalin mentah.
