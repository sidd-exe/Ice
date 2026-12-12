package com.savagetomato.ice.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CodeforcesClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class EnglishClient
