/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit

import android.app.Application
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.librefit.abrafit.AbraFitSeeder
import org.librefit.db.repository.DatasetRepository
import org.librefit.db.repository.UserPreferencesRepository
import org.librefit.db.repository.WorkoutRepository
import org.librefit.di.libreFitModules
import org.librefit.util.GlobalExceptionHandler

class MainApplication : Application() {
    private val globalExceptionHandler: GlobalExceptionHandler by inject()
    private val datasetRepository: DatasetRepository by inject()
    private val workoutRepository: WorkoutRepository by inject()
    private val userPreferencesRepository: UserPreferencesRepository by inject()
    private val abraFitScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()

        // Initialize the Koin container first: every component (Activities, Services,
        // Compose screens) resolves its dependencies from it.
        startKoin {
            androidLogger()
            androidContext(this@MainApplication)
            modules(libreFitModules)
        }

        // Setup global exception handler
        globalExceptionHandler.initialize()

        // Update dataset on each app update
        datasetRepository.updateDatasetOnAppUpdate()

        // AbraFit: preload the A-B-C routines once
        AbraFitSeeder.seedIfNeeded(
            scope = abraFitScope,
            workoutRepository = workoutRepository,
            datasetRepository = datasetRepository,
            preferences = userPreferencesRepository
        )
    }
}
