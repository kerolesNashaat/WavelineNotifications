package com.waveline.localnotifications.data.repository

import com.waveline.localnotifications.data.remote.NotificationApi
import com.waveline.localnotifications.data.remote.NotificationXmlParser
import com.waveline.localnotifications.domain.model.NotificationItem
import com.waveline.localnotifications.domain.repository.NotificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val api: NotificationApi,
    private val parser: NotificationXmlParser,
) : NotificationRepository {

    override suspend fun getNotifications(): List<NotificationItem> = withContext(Dispatchers.IO) {
        val xml = api.getNotificationsXml()
        parser.parse(xml.byteInputStream())
    }
}
