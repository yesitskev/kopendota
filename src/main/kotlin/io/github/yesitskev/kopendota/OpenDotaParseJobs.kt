package io.github.yesitskev.kopendota

import io.github.yesitskev.kopendota.model.ParseJobResponse
import io.github.yesitskev.kopendota.model.decodeOrNull

/**
 * Get a queued parse job.
 *
 * `GET /request/{jobId}`
 *
 * OpenDota answers `null` for a job that has left its queue, which Retrofit cannot return from a service function.
 * That is why this is an extension.
 *
 * A `null` job does not mean the match was parsed: a job also leaves the queue without parsing the replay. Read the
 * match again with [OpenDota.getMatch] and check
 * [hasParsed][io.github.yesitskev.kopendota.model.MatchResponseOdData.hasParsed].
 *
 * @param jobId ID of the job, from [OpenDota.requestParse].
 * @return The job while it is queued, or `null` once it has left the queue or when the ID is unknown.
 */
@Suppress("DEPRECATION")
suspend fun OpenDota.getParseJob(jobId: Long): ParseJobResponse? = getRequestStatus(jobId.toString()).decodeOrNull()
