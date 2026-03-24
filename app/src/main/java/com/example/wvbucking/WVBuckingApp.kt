package com.example.wvbucking

import android.app.Application
import com.example.wvbucking.database.AppDatabase
import com.example.wvbucking.repository.ProductRepository

class WVBuckingApp : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy { ProductRepository(database.productDao()) }
}
