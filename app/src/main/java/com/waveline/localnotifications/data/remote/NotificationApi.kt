package com.waveline.localnotifications.data.remote

import retrofit2.http.GET

/** Retrofit endpoint for the notifications feed (returns raw XML). */
interface NotificationApi {

    @GET("localalerts.php")
    suspend fun getNotificationsXml(): String
}
