package com.ashishranjan.spendlens

import android.app.Application
import com.ashishranjan.spendlens.data.SpendLensDb
import com.ashishranjan.spendlens.data.SpendLensRepository

class SpendLensApp : Application() {
    val db: SpendLensDb by lazy { SpendLensDb(this) }
    val repository: SpendLensRepository by lazy { SpendLensRepository(this, db) }
}
