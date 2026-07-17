package kz.dosym.di

import android.content.Context
import kz.dosym.data.DosymRepository
import kz.dosym.data.local.DosymDatabase
import kz.dosym.data.prefs.UserPrefs
import kz.dosym.data.remote.Network

/** Minimal manual DI. Keeps the data layer framework-agnostic for a future KMP move. */
object ServiceLocator {
    @Volatile private var repo: DosymRepository? = null

    fun repository(context: Context): DosymRepository =
        repo ?: synchronized(this) {
            repo ?: DosymRepository(
                api = Network.createApi(),
                dao = DosymDatabase.get(context).reminderDao(),
                prefs = UserPrefs(context.applicationContext),
            ).also { repo = it }
        }
}
