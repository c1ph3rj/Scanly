package `in`.c1ph3rj.scanly.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import `in`.c1ph3rj.scanly.data.tools.DefaultToolUsageRepository
import `in`.c1ph3rj.scanly.domain.repository.ToolUsageRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ToolUsageModule {
    @Binds
    @Singleton
    abstract fun bindToolUsageRepository(
        repository: DefaultToolUsageRepository,
    ): ToolUsageRepository
}
