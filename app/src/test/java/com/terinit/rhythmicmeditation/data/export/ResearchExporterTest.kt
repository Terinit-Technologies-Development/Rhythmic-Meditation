package com.terinit.rhythmicmeditation.data.export

import com.terinit.rhythmicmeditation.data.local.entity.EveningMeditationEntity
import com.terinit.rhythmicmeditation.data.local.entity.MeditationSessionEntity
import org.junit.Assert.assertTrue
import org.junit.Test

class ResearchExporterTest {

    private val sampleSession = MeditationSessionEntity(
        sessionId = "morning-ad-20261223-0730",
        protocolVersion = 1,
        kind = "MORNING_REQUIRED",
        status = "COMPLETED",
        requiredSeconds = 1800,
        completedQualifiedSeconds = 1800,
        startedAtEpochMs = 1_798_000_000_000L,
        completedAtEpochMs = 1_798_001_800_000L,
        createdAtEpochMs = 1_797_999_900_000L,
        expiresAtEpochMs = null,
        sourceCooldownId = null,
        sourceRhythmicDayId = "ad-20261223-0730",
        interruptionCount = 1,
        pauseCount = 0,
    )

    private val sampleEvening = EveningMeditationEntity(
        attentionDayId = "ad-20261223-0730",
        state = "COMPLETED",
        dueAtEpochMs = 1_798_040_000_000L,
        snoozedUntilEpochMs = null,
        sessionId = "evening-ad-20261223-0730",
        updatedAtEpochMs = 1_798_041_800_000L,
    )

    @Test
    fun toJsonIncludesSchemaSessionsAndEveningRecords() {
        val json = ResearchExporter.toJson(
            appVersion = "1.0.3",
            exportedAtEpochMs = 1_798_050_000_000L,
            sessions = listOf(sampleSession),
            eveningRecords = listOf(sampleEvening),
        )
        assertTrue(json.contains("\"schemaVersion\": 1"))
        assertTrue(json.contains("\"app\": \"rhythmic-meditation\""))
        assertTrue(json.contains("\"sessionId\": \"morning-ad-20261223-0730\""))
        assertTrue(json.contains("\"completedQualifiedSeconds\": 1800"))
        assertTrue(json.contains("\"eveningRecords\""))
    }

    @Test
    fun toCsvFormatsHeaderAndRow() {
        val csv = ResearchExporter.toCsv(listOf(sampleSession))
        val lines = csv.trimEnd().lines()
        assertTrue(lines.size == 2)
        assertTrue(lines[0].startsWith("session_id,protocol_version,kind,"))
        assertTrue(lines[1].contains("morning-ad-20261223-0730,1,MORNING_REQUIRED,COMPLETED,1800,1800"))
    }
}
