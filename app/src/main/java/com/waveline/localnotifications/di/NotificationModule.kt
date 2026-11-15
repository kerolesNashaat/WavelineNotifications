package com.waveline.localnotifications.di

import com.waveline.localnotifications.domain.scheduler.NotificationScheduler
import com.waveline.localnotifications.core.AlarmSchedulerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {

    @Binds
    @Singleton
    abstract fun bindNotificationScheduler(impl: AlarmSchedulerImpl): NotificationScheduler
}
