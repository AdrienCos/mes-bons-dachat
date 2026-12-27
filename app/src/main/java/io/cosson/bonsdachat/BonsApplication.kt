package io.cosson.bonsdachat

import android.app.Application

class BonsApplication : Application() {
    val database by lazy { BonsDatabase.open(this) }
}
