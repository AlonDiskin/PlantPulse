package com.alon.plantpulse.settings.api

import kotlinx.coroutines.flow.Flow

/**
 * Shares the user's chosen [UnitSystem] with the rest of the app.
 *
 * The choice can change while the app is running, so it is offered as a stream
 * that consumers observe for as long as they present quantities.
 */
interface UnitSystemProvider {

    /**
     * Observes the current unit system.
     *
     * Contract:
     * - On collection, the current unit system is emitted first.
     * - Afterwards a value is emitted only when it differs from the previous one.
     * - [UnitSystem.METRIC] is emitted when the user has not saved a choice.
     * - The flow never completes on its own; it runs until collection is cancelled.
     *
     * @return a flow of the current unit system and its subsequent changes.
     */
    fun provideUnitSystem(): Flow<UnitSystem>
}
