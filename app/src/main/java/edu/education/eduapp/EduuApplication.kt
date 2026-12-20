package edu.education.eduapp

import android.app.Application
import edu.education.eduapp.data.EduuFirebaseInitializer

class EduuApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        EduuFirebaseInitializer.initialize(this)
    }
}
