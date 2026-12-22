package com.eszter.skiskiski

import android.app.Application
import com.eszter.skiskiski.data.Repository

/** One per process, so every screen shares the same data. */
class SkiApp : Application() {
    val repository by lazy { Repository(this) }
}
