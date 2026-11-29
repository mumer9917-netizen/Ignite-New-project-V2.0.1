package com.ignitescience.academy

import android.app.Application
import com.ignitescience.academy.data.backup.BackupManager
import com.ignitescience.academy.data.db.AcademyDatabase
import com.ignitescience.academy.data.pdf.PdfReportGenerator
import com.ignitescience.academy.data.prefs.AcademyPreferences
import com.ignitescience.academy.data.repository.AcademyRepository

class IgniteAcademyApp : Application() {
    val database: AcademyDatabase by lazy { AcademyDatabase.getInstance(this) }
    val preferences: AcademyPreferences by lazy { AcademyPreferences(this) }
    val repository: AcademyRepository by lazy { AcademyRepository(database) }
    val backupManager: BackupManager by lazy { BackupManager(this, database, preferences) }
    val pdfGenerator: PdfReportGenerator by lazy { PdfReportGenerator(this) }
}
