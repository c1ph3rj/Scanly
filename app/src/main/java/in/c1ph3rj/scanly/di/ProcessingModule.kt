package `in`.c1ph3rj.scanly.di

import `in`.c1ph3rj.scanly.data.processing.DefaultDocumentEngine
import `in`.c1ph3rj.scanly.domain.processing.DocumentEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ProcessingModule {
    @Binds
    @Singleton
    abstract fun bindDocumentEngine(
        engine: DefaultDocumentEngine,
    ): DocumentEngine
}
