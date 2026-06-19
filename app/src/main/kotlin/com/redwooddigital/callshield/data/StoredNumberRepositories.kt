package com.redwooddigital.callshield.data

import android.content.Context

object StoredNumberRepositories {
    fun forContext(context: Context): StoredNumberRepository =
        StoredNumberRepository(
            CallShieldDatabase.getInstance(context).storedNumberDao()
        )
}
