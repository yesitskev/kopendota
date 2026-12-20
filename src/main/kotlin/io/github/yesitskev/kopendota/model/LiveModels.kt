package io.github.yesitskev.kopendota.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * An ongoing game.
 *
 * Returned by the `GET /live` endpoint.
 *
 * @see io.github.yesitskev.kopendota.OpenDota.getLiveGames
 */
@Serializable
data class LiveResponse(
    /** The Unix timestamp at which the game became live. */
    @SerialName("activate_time") val activateTime: Long? = null,
    /** The Unix timestamp at which the game stopped being live, or 0 while it still is. */
    @SerialName("deactivate_time") val deactivateTime: Long? = null,
    /** Steam ID of the game server. */
    @SerialName("server_steam_id") val serverSteamId: Long? = null,
    /** ID of the lobby. */
    @SerialName("lobby_id") val lobbyId: Long? = null,
    /** ID of the league, or 0 outside of one. */
    @SerialName("league_id") val leagueId: Long? = null,
    /** Integer corresponding to lobby type of match. */
    @SerialName("lobby_type") val lobbyType: Long? = null,
    /** Game clock, in seconds. */
    @SerialName("game_time") val gameTime: Long? = null,
    /** Broadcast delay, in seconds. */
    @SerialName("delay") val delay: Long? = null,
    /** Number of spectators. */
    @SerialName("spectators") val spectators: Long? = null,
    /** Integer corresponding to game mode played. */
    @SerialName("game_mode") val gameMode: Long? = null,
    /** Average MMR of the players. */
    @SerialName("average_mmr") val averageMmr: Long? = null,
    /** The ID number of the match assigned by Valve. */
    @SerialName("match_id") val matchId: Long? = null,
    /** ID of the series, or 0 outside of one. */
    @SerialName("series_id") val seriesId: Long? = null,
    /** The Radiant's team name, empty without a team. */
    @SerialName("team_name_radiant") val teamNameRadiant: String? = null,
    /** The Dire's team name, empty without a team. */
    @SerialName("team_name_dire") val teamNameDire: String? = null,
    /** ID of the Radiant team's logo, `0` without a team. */
    @SerialName("team_logo_radiant") val teamLogoRadiant: String? = null,
    /** ID of the Dire team's logo, `0` without a team. */
    @SerialName("team_logo_dire") val teamLogoDire: String? = null,
    /** The Radiant's team ID, or 0 without a team. */
    @SerialName("team_id_radiant") val teamIdRadiant: Long? = null,
    /** The Dire's team ID, or 0 without a team. */
    @SerialName("team_id_dire") val teamIdDire: Long? = null,
    /** Score the list of live games is sorted by. */
    @SerialName("sort_score") val sortScore: Long? = null,
    /** The Unix timestamp at which the game was last updated. */
    @SerialName("last_update_time") val lastUpdateTime: Long? = null,
    /** Net worth lead of the Radiant, negative when the Dire lead. */
    @SerialName("radiant_lead") val radiantLead: Long? = null,
    /** Number of kills the Radiant team has. */
    @SerialName("radiant_score") val radiantScore: Long? = null,
    /** Number of kills the Dire team has. */
    @SerialName("dire_score") val direScore: Long? = null,
    /** Players in the game. */
    @SerialName("players") val players: List<LiveResponsePlayers>? = null,
    /** Bitmask of which buildings are still standing. */
    @SerialName("building_state") val buildingState: Long? = null,
    /** Battle Cup tournament ID, or 0 outside of one. */
    @SerialName("weekend_tourney_tournament_id") val weekendTourneyTournamentId: Long? = null,
    /** Battle Cup division. */
    @SerialName("weekend_tourney_division") val weekendTourneyDivision: Long? = null,
    /** Battle Cup tier. */
    @SerialName("weekend_tourney_skill_level") val weekendTourneySkillLevel: Long? = null,
    /** Round of the Battle Cup bracket. */
    @SerialName("weekend_tourney_bracket_round") val weekendTourneyBracketRound: Long? = null,
    /** Difficulty of a custom game. */
    @SerialName("custom_game_difficulty") val customGameDifficulty: Long? = null,
    /** Whether the players are being drafted. */
    @SerialName("is_player_draft") val isPlayerDraft: Boolean? = null,
    /** Whether the game can be spectated. */
    @SerialName("is_watch_eligible") val isWatchEligible: Boolean? = null,
)

/**
 * A player in an ongoing game. The registration fields are only returned for registered pros.
 *
 * Nested payload of [LiveResponse].
 */
@Serializable
data class LiveResponsePlayers(
    /** The player account ID. */
    @SerialName("account_id") val accountId: Long? = null,
    /** The ID value of the hero played, or 0 before one is picked. */
    @SerialName("hero_id") val heroId: Long? = null,
    /** Slot of the player in the team. */
    @SerialName("team_slot") val teamSlot: Long? = null,
    /** Team of the player. 0: Radiant. 1: Dire. */
    @SerialName("team") val team: Long? = null,
    /** Verified player name, e.g. 'Miracle-'. */
    @SerialName("name") val name: String? = null,
    /** Two letter country code of the player. */
    @SerialName("country_code") val countryCode: String? = null,
    /** Role the player is registered as. 1: core. 2: support. */
    @SerialName("fantasy_role") val fantasyRole: Long? = null,
    /** Team ID of the team the player is registered to. */
    @SerialName("team_id") val teamId: Long? = null,
    /** Name of the team the player is registered to. */
    @SerialName("team_name") val teamName: String? = null,
    /** Tag of the team the player is registered to. */
    @SerialName("team_tag") val teamTag: String? = null,
    /** Whether the player's team registration is locked. */
    @SerialName("is_locked") val isLocked: Boolean? = null,
    /** Whether the player is a registered pro. */
    @SerialName("is_pro") val isPro: Boolean? = null,
    /** When the registration lock lifts. */
    @SerialName("locked_until") val lockedUntil: Long? = null,
)
