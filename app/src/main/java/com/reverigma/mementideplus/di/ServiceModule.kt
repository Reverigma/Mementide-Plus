package com.reverigma.mementideplus.di

import com.reverigma.mementideplus.data.service.PaymentGateway
import com.reverigma.mementideplus.data.service.StubPaymentGateway
import com.reverigma.mementideplus.data.service.SystemTimeProvider
import com.reverigma.mementideplus.data.service.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** 平台B 本地桩服务绑定（联网后替换实现即可，接口不变） */
@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {

    @Binds
    @Singleton
    abstract fun bindPaymentGateway(impl: StubPaymentGateway): PaymentGateway

    @Binds
    @Singleton
    abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider
}
