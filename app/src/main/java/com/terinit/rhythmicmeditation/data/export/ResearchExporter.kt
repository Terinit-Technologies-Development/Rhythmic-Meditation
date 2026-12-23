package com.terinit.rhythmicmeditation.data.export

import com.terinit.rhythmicmeditation.data.local.entity.EveningMeditationEntity
import com.terinit.rhythmicmeditation.data.local.entity.MeditationSessionEntity

/**
 * Privacy-preserving local research export (JSON & CSV) for TER-RES-RHY-2027-001.
 * Exports timestamps, session kinds, qualified monotonic seconds, status, and
 * interruption counts only — zero PII, audio, or biometric data.
 */
object ResearchExporter {

    fun toJson(
        appVersion: String,
        exportedAtEpochMs: Long,
        sessions: List<MeditationSessionEntity>,
        eveningRecords: List<EveningMeditationEntity>,
    ): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"schemaVersion\": 1,\n")
        sb.append("  \"app\": \"rhythmic-meditation\",\n")
        sb.append("  \"appVersion\": \"").append(jsonEscape(appVersion)).append("\",\n")
        sb.append("  \"exportedAt\": ").append(exportedAtEpochMs).append(",\n")
        sb.append("  \"sessions\": [\n")
        sessions.forEachIndexed { idx, s ->
            sb.append("    {\n")
            sb.append("      \"sessionId\": \"").append(jsonEscape(s.sessionId)).append("\",\n")
            sb.append("      \"protocolVersion\": ").append(s.protocolVersion).append(",\n")
            sb.append("      \"kind\": \"").append(jsonEscape(s.kind)).append("\",\n")
            sb.append("      \"status\": \"").append(jsonEscape(s.status)).append("\",\n")
            sb.append("      \"requiredSeconds\": ").append(s.requiredSeconds).append(",\n")
            sb.append("      \"completedQualifiedSeconds\": ").append(s.completedQualifiedSeconds).append(",\n")
            sb.append("      \"startedAtEpochMs\": ").append(s.startedAtEpochMs ?: "null").append(",\n")
            sb.append("      \"completedAtEpochMs\": ").append(s.completedAtEpochMs ?: "null").append(",\n")
            sb.append("      \"createdAtEpochMs\": ").append(s.createdAtEpochMs).append(",\n")
            sb.append("      \"sourceRhythmicDayId\": ").append(nullableJsonString(s.sourceRhythmicDayId)).append(",\n")
            sb.append("      \"sourceCooldownId\": ").append(nullableJsonString(s.sourceCooldownId)).append(",\n")
            sb.append("      \"interruptionCount\": ").append(s.interruptionCount).append(",\n")
            sb.append("      \"pauseCount\": ").append(s.pauseCount).append("\n")
            sb.append("    }")
            if (idx < sessions.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ],\n")
        sb.append("  \"eveningRecords\": [\n")
        eveningRecords.forEachIndexed { idx, e ->
            sb.append("    {\n")
            sb.append("      \"attentionDayId\": \"").append(jsonEscape(e.attentionDayId)).append("\",\n")
            sb.append("      \"state\": \"").append(jsonEscape(e.state)).append("\",\n")
            sb.append("      \"dueAtEpochMs\": ").append(e.dueAtEpochMs ?: "null").append(",\n")
            sb.append("      \"snoozedUntilEpochMs\": ").append(e.snoozedUntilEpochMs ?: "null").append(",\n")
            sb.append("      \"sessionId\": ").append(nullableJsonString(e.sessionId)).append(",\n")
            sb.append("      \"updatedAtEpochMs\": ").append(e.updatedAtEpochMs).append("\n")
            sb.append("    }")
            if (idx < eveningRecords.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun toCsv(sessions: List<MeditationSessionEntity>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "session_id,protocol_version,kind,status,required_seconds,completed_qualified_seconds," +
                "started_at_ms,completed_at_ms,created_at_ms,source_rhythmic_day_id,source_cooldown_id," +
                "interruption_count,pause_count"
        )
        for (s in sessions) {
            sb.appendLine(
                listOf(
                    s.sessionId,
                    s.protocolVersion.toString(),
                    s.kind,
                    s.status,
                    s.requiredSeconds.toString(),
                    s.completedQualifiedSeconds.toString(),
                    s.startedAtEpochMs?.toString() ?: "",
                    s.completedAtEpochMs?.toString() ?: "",
                    s.createdAtEpochMs.toString(),
                    s.sourceRhythmicDayId ?: "",
                    s.sourceCooldownId ?: "",
                    s.interruptionCount.toString(),
                    s.pauseCount.toString(),
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun nullableJsonString(value: String?): String =
        if (value == null) "null" else "\"${jsonEscape(value)}\""

    private fun jsonEscape(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }

    private fun csvEscape(raw: String): String =
        if (raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }
}
