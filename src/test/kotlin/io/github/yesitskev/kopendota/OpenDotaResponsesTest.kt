package io.github.yesitskev.kopendota

import io.github.yesitskev.kopendota.model.PlayerCountsResponse
import io.github.yesitskev.kopendota.model.PlayerCountsResponseCount
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class OpenDotaResponsesTest {

    private lateinit var server: MockWebServer

    @BeforeEach
    fun startServer() {
        server = MockWebServer()
        server.start()
    }

    @AfterEach
    fun stopServer() {
        server.close()
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/responses/$name.json")) { "No recorded response named $name" }
            .use { it.readBytes().decodeToString() }

    /** Answers [call] with the recorded response [name], and checks it was made as [method] to [path]. */
    private suspend fun <T> respond(
        name: String,
        path: String,
        method: String = "GET",
        json: Json = STRICT_JSON,
        call: suspend OpenDota.() -> T,
    ): T {
        server.enqueue(MockResponse.Builder().code(200).body(fixture(name)).build())

        val response = OpenDotaClient(json = json, baseUrl = server.url("/").toString()).use { it.openDota.call() }

        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS)) { "No request was made" }
        assertEquals(path, request.url.encodedPath)
        assertEquals(method, request.method)
        return response
    }

    private companion object {

        /** Fails on a field the models do not map, so a fixture cannot hold one unnoticed. */
        val STRICT_JSON: Json = Json { ignoreUnknownKeys = false }
    }

    @Nested
    inner class OpenDotaResponsesPlayers {

        private val accountId = 70388657L

        @Test
        fun `getPlayer maps the ranks, aliases and profile`() = runTest {
            val player = respond("player", "/players/70388657") { getPlayer(accountId) }

            assertEquals(80.0, player.rankTier)
            assertEquals(2946.0, player.leaderboardRank)
            assertEquals(4574.654, player.computedMmr)
            assertNull(player.computedMmrTurbo)
            assertEquals(2, player.aliases?.size)
            assertEquals(accountId, player.profile?.accountId)
            assertEquals("Dendi", player.profile?.name)
            assertEquals(true, player.profile?.plus)
            assertEquals(true, player.profile?.fhUnavailable)
        }

        @Test
        fun `getPlayerWinLoss maps the wins and losses`() = runTest {
            val winLoss = respond("player-win-loss", "/players/70388657/wl") { getPlayerWinLoss(accountId) }

            assertEquals(11634L, winLoss.win)
            assertEquals(10820L, winLoss.lose)
        }

        @Test
        fun `getPlayerRecentMatches maps the matches`() = runTest {
            val matches = respond("player-recent-matches", "/players/70388657/recentMatches") {
                getPlayerRecentMatches(accountId)
            }

            assertEquals(listOf(9155017689L, 9154868622L), matches.map { it.matchId })
            assertEquals(394L, matches.first().xpPerMin)
            assertEquals(20L, matches.first().towerDamage)
            assertEquals(true, matches.first().isRoaming)
        }

        @Test
        fun `getPlayerMatches maps the default columns`() = runTest {
            val matches = respond("player-matches", "/players/70388657/matches") { getPlayerMatches(accountId) }

            val match = matches.first()
            assertEquals(2, matches.size)
            assertEquals(9155017689L, match.matchId)
            assertEquals(150L, match.heroId)
            assertEquals(22L, match.version)
            assertNull(match.averageRank)
            assertNull(match.xpPerMin)
        }

        @Test
        fun `getPlayerMatches maps the projected columns`() = runTest {
            val match = respond("player-matches-projected", "/players/70388657/matches") {
                getPlayerMatches(accountId, project = "xp_per_min")
            }.first()

            assertEquals(394L, match.xpPerMin)
            assertEquals(244L, match.goldPerMin)
            assertEquals(10477L, match.heroDamage)
            assertEquals(0L, match.heroHealing)
            assertEquals(59L, match.lastHits)
            assertEquals(2L, match.lane)
            assertEquals(2L, match.laneRole)
            assertEquals(true, match.isRoaming)
            assertEquals(443L, match.cluster)
            assertNull(match.heroId)
        }

        @Test
        fun `getPlayerHeroes maps the record on each hero`() = runTest {
            val hero = respond("player-heroes", "/players/70388657/heroes") { getPlayerHeroes(accountId) }.first()

            assertEquals(39L, hero.heroId)
            assertEquals(1563L, hero.games)
            assertEquals(845L, hero.win)
            assertEquals(1450L, hero.againstGames)
        }

        @Test
        fun `getPlayerPeers maps the record with each peer`() = runTest {
            val peer = respond("player-peers", "/players/70388657/peers") { getPlayerPeers(accountId) }.first()

            assertEquals(1432L, peer.games)
            assertEquals(1350L, peer.withGames)
            assertEquals(629301L, peer.withGpmSum)
            assertNull(peer.name)
        }

        @Test
        fun `getPlayerPros maps the record with each pro`() = runTest {
            val pro = respond("player-pros", "/players/70388657/pros") { getPlayerPros(accountId) }.first()

            assertEquals("Puppey", pro.name)
            assertEquals("Team Secret", pro.teamName)
            assertEquals(751L, pro.games)
            assertEquals("Puppey", pro.personaname)
            assertEquals("2025-12-06T15:28:58.000Z", pro.lastMatchTime)
            assertEquals(true, pro.isPro)
        }

        @Test
        fun `getPlayerTotals maps the total of each field`() = runTest {
            val total = respond("player-totals", "/players/70388657/totals") { getPlayerTotals(accountId) }.first()

            assertEquals("kills", total.field)
            assertEquals(22454L, total.n)
            assertEquals(198081.0, total.sum)
        }

        @Test
        fun `getPlayerCounts maps the record of each category`() = runTest {
            val counts = respond("player-counts", "/players/70388657/counts") { getPlayerCounts(accountId) }

            val stayed = checkNotNull(counts.leaverStatus).jsonObject.getValue("0").jsonObject
            assertEquals(21640, stayed.getValue("games").jsonPrimitive.int)
            assertEquals(setOf("2", "3"), counts.patch?.jsonObject?.keys)
            assertEquals(6240L, counts.isRadiant?.get("1")?.win)
        }

        @Test
        fun `getPlayerCounts decodes the record of each category`() = runTest {
            val counts = respond("player-counts", "/players/70388657/counts") { getPlayerCounts(accountId) }

            assertEquals(PlayerCountsResponseCount(games = 21640, win = 11472), counts.leaverStatusCounts?.get("0"))
            assertEquals(867L, counts.gameModeCounts?.get("0")?.win)
            assertEquals(2761L, counts.lobbyTypeCounts?.get("1")?.games)
            assertEquals(452L, counts.laneRoleCounts?.get("1")?.win)
            assertEquals(227L, counts.regionCounts?.get("0")?.games)
            assertEquals(313L, counts.patchCounts?.get("2")?.games)
        }

        @Test
        fun `decodes an absent or null category to null`() {
            assertNull(PlayerCountsResponse().patchCounts)
            assertNull(PlayerCountsResponse(patch = JsonNull).patchCounts)
        }

        @Test
        @Suppress("DEPRECATION")
        fun `getPlayerHistograms returns the buckets of the field`() = runTest {
            val buckets = respond("player-histograms", "/players/70388657/histograms/kills") {
                getPlayerHistograms(accountId, field = "kills")
            }

            assertEquals(listOf(1440, 2750), buckets.map { it.jsonObject.getValue("games").jsonPrimitive.int })
        }

        @Test
        fun `getPlayerHistogramBuckets maps the buckets of the field`() = runTest {
            val buckets = respond("player-histograms", "/players/70388657/histograms/kills") {
                getPlayerHistogramBuckets(accountId, field = "kills")
            }

            assertEquals(listOf(0.0, 2.0), buckets.map { it.x })
            assertEquals(1440L, buckets.first().games)
            assertEquals(203L, buckets.first().win)
        }

        @Test
        fun `getPlayerWardMap maps the wards by coordinate`() = runTest {
            val wardMap = respond("player-ward-map", "/players/70388657/wardmap") { getPlayerWardMap(accountId) }

            assertEquals(setOf("73", "74", "87"), wardMap.obs?.jsonObject?.keys)
            assertEquals(setOf("79", "80", "81"), wardMap.sen?.jsonObject?.keys)
            assertEquals(1L, wardMap.obsCounts?.get("73")?.get("154"))
            assertEquals(1L, wardMap.senCounts?.get("79")?.get("103"))
        }

        @Test
        fun `getPlayerWordCloud maps the word counts`() = runTest {
            val words = respond("player-word-cloud", "/players/70388657/wordcloud") { getPlayerWordCloud(accountId) }

            assertEquals(1, words.myWordCounts?.jsonObject?.getValue("gold")?.jsonPrimitive?.int)
            assertEquals(1, words.allWordCounts?.jsonObject?.getValue("alch")?.jsonPrimitive?.int)
            assertEquals(mapOf("gold" to 1L, "is" to 1L, "mars" to 1L), words.myWords)
            assertEquals(2L, words.allWords?.get("-"))
        }

        @Test
        fun `getPlayerRatings maps the rating history`() = runTest {
            val rating = respond("player-ratings", "/players/70388657/ratings") { getPlayerRatings(accountId) }.single()

            assertEquals(accountId, rating.accountId)
            assertEquals(9155017689L, rating.matchId)
            assertEquals(80L, rating.rankTier)
        }

        @Test
        fun `getPlayerRankings maps the rank on each hero`() = runTest {
            val ranking =
                respond("player-rankings", "/players/70388657/rankings") { getPlayerRankings(accountId) }.first()

            assertEquals(39L, ranking.heroId)
            assertEquals(4538.7524, ranking.score)
            assertEquals(0.9999698688748216, ranking.percentRank)
        }

        @Test
        fun `refreshPlayer returns an empty acknowledgement`() = runTest {
            val acknowledgement =
                respond("refresh-player", "/players/1016/refresh", method = "POST") { refreshPlayer(1016L) }

            assertEquals(JsonObject(emptyMap()), acknowledgement)
        }

        @Test
        fun `getPlayer maps the profile a refresh changed`() = runTest {
            val path = "/players/1016"

            val before = respond("player-1016-before-refresh", path) { getPlayer(1016L) }
            respond("refresh-player", "$path/refresh", method = "POST") { refreshPlayer(1016L) }
            val after = respond("player-1016", path) { getPlayer(1016L) }

            assertEquals("player-16", before.profile?.personaname)
            assertEquals("player-16-renamed", after.profile?.personaname)
            assertNotEquals(before.profile?.avatar, after.profile?.avatar)
            assertEquals(before.profile?.accountId, after.profile?.accountId)
            assertEquals(before.rankTier, after.rankTier)
            assertEquals(before.aliases, after.aliases)
        }

        @Test
        fun `getPlayer maps a player without a pro name or a leaderboard rank`() = runTest {
            val player = respond("player-1016", "/players/1016") { getPlayer(1016L) }

            assertNull(player.profile?.name)
            assertNull(player.leaderboardRank)
            assertEquals(42.0, player.rankTier)
            assertEquals(3000.125, player.computedMmr)
            assertEquals(2500.375, player.computedMmrTurbo)
            assertEquals("2026-05-01T00:00:00.000Z", player.profile?.lastLogin)
            assertEquals(4, player.aliases?.size)
        }

        @Test
        fun `getTopPlayers maps a fractional rating estimate`() = runTest {
            val players = respond("top-players", "/topPlayers") { getTopPlayers() }

            assertEquals(listOf(6210.36, 5699.1216), players.map { it.computedMmr })
            assertEquals(4.367923, players.first().delta)
            assertEquals(100.0, players.first().rd)
            assertEquals(42L, players.first().rankTier)
            assertEquals("2026-12-09T20:59:24.407Z", players.first().lastRatedAt)
        }

        @Test
        fun `getProPlayers maps the registered team`() = runTest {
            val player = respond("pro-players", "/proPlayers") { getProPlayers() }.first()

            assertEquals(1111506L, player.accountId)
            assertEquals("LINE", player.name)
            assertEquals(10260822L, player.teamId)
            assertEquals("2026-12-19T17:52:33.000Z", player.lastMatchTime)
            assertEquals(true, player.plus)
            assertNull(player.computedMmr)
        }

        @Test
        fun `search maps the matching players`() = runTest {
            val players = respond("search", "/search") { search("dendi") }

            assertEquals(2, players.size)
            assertEquals("2026-12-20T01:50:16.000Z", players.first().lastMatchTime)
            assertEquals(1.0, players.first().sml)
        }
    }

    @Nested
    inner class OpenDotaResponsesMatches {

        @Test
        fun `getProMatches maps the teams and the series`() = runTest {
            val match = respond("pro-matches", "/proMatches") { getProMatches() }.first()

            assertEquals(9155562261L, match.matchId)
            assertEquals("Team Lynx", match.radiantName)
            assertEquals("CyberHero", match.direName)
            assertEquals(1180556L, match.seriesId)
            assertEquals(22L, match.version)
            assertEquals(true, match.radiantWin)
        }

        @Test
        fun `getPublicMatches maps the line ups`() = runTest {
            val matches = respond("public-matches", "/publicMatches") { getPublicMatches() }

            assertEquals(31L, matches.first().avgRankTier)
            assertEquals(listOf(55L, 70L, 23L, 150L), matches.last().radiantTeam)
            assertEquals(emptyList<Long>(), matches.last().direTeam)
        }

        @Test
        fun `getParsedMatches maps the match ids`() = runTest {
            val matches = respond("parsed-matches", "/parsedMatches") { getParsedMatches() }

            assertEquals(listOf(9156130571L, 9156129925L), matches.map { it.matchId })
        }

        @Test
        @Suppress("DEPRECATION")
        fun `findMatches returns the matches of the line ups`() = runTest {
            val matches = respond("find-matches", "/findMatches") {
                findMatches(teamA = listOf(14L), teamB = listOf(86L))
            }

            assertEquals(
                listOf(9156125597L, 9156121061L),
                matches.map { it.jsonObject.getValue("match_id").jsonPrimitive.long },
            )
        }

        @Test
        @Suppress("DEPRECATION")
        fun `getLive returns the ongoing games`() = runTest {
            val games = respond("live", "/live") { getLive() }

            assertEquals(2, games.size)
            assertEquals(6259, games.first().jsonObject.getValue("average_mmr").jsonPrimitive.int)
            assertEquals(2, games.first().jsonObject.getValue("players").jsonArray.size)
        }

        @Test
        fun `getLiveGames maps the ongoing games`() = runTest {
            val games = respond("live", "/live") { getLiveGames() }

            val game = games.first()
            assertEquals(9155980533L, game.matchId)
            assertEquals(30159396208818862L, game.lobbyId)
            assertEquals(6259L, game.averageMmr)
            assertEquals(108779L, game.radiantLead)
            assertEquals(145L, game.players?.first()?.heroId)
            assertNull(game.players?.first()?.name)
        }

        @Test
        fun `getLiveGames maps the registration of a pro`() = runTest {
            val games = respond("live", "/live") { getLiveGames() }

            val pro = checkNotNull(games.last().players).last()
            assertEquals("JACKBOYS", pro.name)
            assertEquals("Team Nemesis", pro.teamName)
        }

        @Test
        fun `findMatchesByHeroes maps the matches of the line ups`() = runTest {
            val match = respond("find-matches", "/findMatches") {
                findMatchesByHeroes(teamA = listOf(14L), teamB = listOf(86L))
            }.first()

            assertEquals(9156125597L, match.matchId)
            assertEquals(listOf(61L, 35L, 94L, 14L, 4L), match.teamA)
            assertEquals(listOf(6L, 11L, 86L, 63L, 32L), match.teamB)
            assertEquals(false, match.teamAWin)
        }

        @Test
        fun `requestParse maps the queued job`() = runTest {
            val request = respond("submit-request", "/request/9156147487", method = "POST") {
                requestParse(9156147487L)
            }

            assertEquals(784919652L, request.job?.jobId)
        }

        @Test
        fun `getParseJob maps a job that is still queued`() = runTest {
            val job = respond("request-status", "/request/784919652") { getParseJob(784919652L) }

            assertEquals(784919652L, job?.jobId)
            assertEquals(784919652L, job?.id)
            assertEquals("parse", job?.type)
            assertEquals("2026-12-20T04:27:49.996Z", job?.timestamp)
            assertEquals("2026-12-20T04:27:49.996Z", job?.nextAttemptTime)
            assertEquals(1L, job?.attempts)
            assertEquals(-1L, job?.priority)
            assertEquals("parse:9156147487", job?.jobKey)
            assertEquals(9156147487L, job?.data?.matchId)
        }

        @Test
        fun `getParseJob returns null for a job that left the queue`() = runTest {
            val job = respond("request-status-finished", "/request/784919652") { getParseJob(784919652L) }

            assertNull(job)
        }

        @Test
        fun `getRecords maps the top performances`() = runTest {
            val record = respond("records", "/records/kills") { getRecords("kills") }.first()

            assertEquals(9155887578L, record.matchId)
            assertEquals(2L, record.heroId)
            assertEquals(56L, record.score)
        }

        @Test
        @Suppress("DEPRECATION")
        fun `submitRequest returns the queued job`() = runTest {
            val request = respond("submit-request", "/request/9156147487", method = "POST") {
                submitRequest(9156147487L)
            }

            val job = request.jsonObject.getValue("job").jsonObject
            assertEquals(784919652L, job.getValue("jobId").jsonPrimitive.long)
        }

        @Test
        @Suppress("DEPRECATION")
        fun `getRequestStatus returns the state of the job`() = runTest {
            val status = respond("request-status", "/request/784919652") { getRequestStatus("784919652") }

            assertEquals(784919652L, status.jsonObject.getValue("jobId").jsonPrimitive.long)
        }
    }

    @Nested
    inner class OpenDotaResponsesHeroes {

        private val heroId = 14L

        @Test
        fun `getHeroes maps the heroes`() = runTest {
            val heroes = respond("heroes", "/heroes") { getHeroes() }

            assertEquals(listOf("Anti-Mage", "Axe"), heroes.map { it.localizedName })
            assertEquals(listOf("Carry", "Escape", "Nuker"), heroes.first().roles)
            assertEquals(2L, heroes.first().legs)
        }

        @Test
        fun `getHeroStats maps whole and fractional mana regeneration`() = runTest {
            val heroes = respond("hero-stats", "/heroStats") { getHeroStats() }

            assertEquals(listOf("Anti-Mage", "Earthshaker"), heroes.map { it.localizedName })
            assertEquals(listOf(0.0, 0.25), heroes.map { it.baseManaRegen })
            assertEquals(147751L, heroes.first().turboPicks)
            assertEquals(listOf("am", "wei"), heroes.first().aliases)
            assertEquals(345964L, heroes.first().pubPick)
            assertEquals(166269L, heroes.first().pubWin)
            assertEquals(7, heroes.first().pubPickTrend?.size)
        }

        @Test
        fun `getHeroMatches maps the matches`() = runTest {
            val match = respond("hero-matches", "/heroes/14/matches") { getHeroMatches(heroId) }.first()

            assertEquals(9155349765L, match.matchId)
            assertEquals(18390L, match.leagueid)
            assertEquals(true, match.radiant)
            assertEquals(128L, match.playerSlot)
            assertEquals(3L, match.kills)
            assertEquals(5L, match.deaths)
            assertEquals(8L, match.assists)
        }

        @Test
        fun `getHeroMatchups maps the record against each hero`() = runTest {
            val matchup = respond("hero-matchups", "/heroes/14/matchups") { getHeroMatchups(heroId) }.first()

            assertEquals(11L, matchup.heroId)
            assertEquals(301L, matchup.gamesPlayed)
            assertEquals(156L, matchup.wins)
            assertEquals(47L, matchup.advantage)
        }

        @Test
        fun `getHeroDurations maps the record of each duration`() = runTest {
            val durations = respond("hero-durations", "/heroes/14/durations") { getHeroDurations(heroId) }

            assertEquals(listOf(300L, 600L), durations.map { it.durationBin })
            assertEquals(40L, durations.first().gamesPlayed)
        }

        @Test
        fun `getHeroPlayers maps the record of each player`() = runTest {
            val players = respond("hero-players", "/heroes/14/players") { getHeroPlayers(heroId) }

            assertEquals(listOf(375L, 335L), players.map { it.gamesPlayed })
            assertEquals(192L, players.first().wins)
            assertNull(players.first().teamId)
        }

        @Test
        fun `getHeroItemPopularity maps the purchases by item id`() = runTest {
            val popularity =
                respond("hero-item-popularity", "/heroes/14/itemPopularity") { getHeroItemPopularity(heroId) }

            assertEquals(mapOf("11" to 9L, "12" to 5L), popularity.startGameItems)
            assertEquals(mapOf("1" to 1L, "3" to 2L), popularity.earlyGameItems)
            assertEquals(mapOf("1" to 60L, "3" to 3L), popularity.midGameItems)
            assertEquals(mapOf("1" to 22L, "24" to 1L), popularity.lateGameItems)
        }

        @Test
        fun `getRankings maps the top players of the hero`() = runTest {
            val rankings = respond("rankings", "/rankings") { getRankings("14") }

            assertEquals(heroId, rankings.heroId)
            assertEquals(listOf(4632.0386, 4614.639), rankings.rankings?.map { it.score })
        }

        @Test
        fun `getBenchmarks maps the percentiles of each stat`() = runTest {
            val benchmarks = respond("benchmarks", "/benchmarks") { getBenchmarks("14") }

            assertEquals(heroId, benchmarks.heroId)
            assertEquals(listOf(259.0, 296.0), benchmarks.result?.goldPerMin?.map { it.value })
            assertEquals(listOf(0.1, 0.2), benchmarks.result?.towerDamage?.map { it.percentile })
        }
    }

    @Nested
    inner class OpenDotaResponsesLeagues {

        private val leagueId = 15728L

        @Test
        fun `getLeagues maps the leagues`() = runTest {
            val leagues = respond("leagues", "/leagues") { getLeagues() }

            assertEquals(listOf(1042L, 1875L), leagues.map { it.leagueid })
        }

        @Test
        fun `getLeague maps the single league`() = runTest {
            val league = respond("league", "/leagues/15728") { getLeague(leagueId) }

            assertEquals(leagueId, league.leagueid)
            assertEquals("The International 2023", league.name)
            assertEquals("premium", league.tier)
        }

        @Test
        fun `getLeagueMatches maps the matches`() = runTest {
            val matches = respond("league-matches", "/leagues/15728/matches") { getLeagueMatches(leagueId) }

            assertEquals(listOf(7406531302L, 7406482053L), matches.map { it.matchId })
            assertEquals(8599101L, matches.first().radiantTeamId)
        }

        @Test
        fun `getLeagueMatchIds maps the match ids`() = runTest {
            val matchIds = respond("league-match-ids", "/leagues/15728/matchIds") { getLeagueMatchIds(leagueId) }

            assertEquals(listOf(7406531302L, 7406482053L), matchIds)
        }

        @Test
        fun `getLeagueTeams maps the teams`() = runTest {
            val teams = respond("league-teams", "/leagues/15728/teams") { getLeagueTeams(leagueId) }

            assertEquals(listOf("LGD Gaming", "Shopify Rebellion"), teams.map { it.name })
        }
    }

    @Nested
    inner class OpenDotaResponsesTeams {

        private val teamId = 2163L

        @Test
        fun `getTeams maps the teams`() = runTest {
            val teams = respond("teams", "/teams") { getTeams() }

            assertEquals(listOf("Team Yandex", "Team Liquid"), teams.map { it.name })
        }

        @Test
        fun `getTeam maps the single team`() = runTest {
            val team = respond("team", "/teams/2163") { getTeam(teamId) }

            assertEquals(teamId, team.teamId)
            assertEquals("Liquid", team.tag)
            assertEquals(1556.7753, team.rating)
            assertEquals(19.952961, team.delta)
            assertEquals(9141880784L, team.matchId)
            assertEquals("https://steamcdn-a.akamaihd.net/apps/dota2/images/team_logos/2163.png", team.logoUrl)
        }

        @Test
        fun `getTeamMatches maps the matches`() = runTest {
            val matches = respond("team-matches", "/teams/2163/matches") { getTeamMatches(teamId) }

            assertEquals(listOf(9141880784L, 9141732924L), matches.map { it.matchId })
            assertEquals("Team Yandex", matches.first().opposingTeamName)
        }

        @Test
        fun `getTeamPlayers maps the players`() = runTest {
            val players = respond("team-players", "/teams/2163/players") { getTeamPlayers(teamId) }

            assertEquals(listOf("m1CKe", "Boxi"), players.map { it.name })
            assertEquals(true, players.first().isCurrentTeamMember)
        }

        @Test
        fun `getTeamHeroes maps the heroes by their localized name`() = runTest {
            val heroes = respond("team-heroes", "/teams/2163/heroes") { getTeamHeroes(teamId) }

            assertEquals(listOf("Rubick", "Tusk"), heroes.map { it.localizedName })
            assertEquals(402L, heroes.first().gamesPlayed)
        }
    }

    @Nested
    inner class OpenDotaResponsesScenarios {

        @Test
        fun `getItemTimings maps the win rate of each timing`() = runTest {
            val timing = respond("scenario-item-timings", "/scenarios/itemTimings") {
                getItemTimings(item = "blink")
            }.first()

            assertEquals("blink", timing.item)
            assertEquals(450L, timing.time)
            assertEquals("30", timing.games)
            assertEquals("17", timing.wins)
        }

        @Test
        fun `getLaneRoles maps the win rate of each role`() = runTest {
            val role = respond("scenario-lane-roles", "/scenarios/laneRoles") { getLaneRoles(laneRole = "2") }.first()

            assertEquals(2L, role.laneRole)
            assertEquals(900L, role.time)
            assertEquals("12", role.games)
        }

        @Test
        fun `getMiscScenarios maps the win rate of each scenario`() = runTest {
            val scenario = respond("scenario-misc", "/scenarios/misc") { getMiscScenarios("first_blood") }.first()

            assertEquals("first_blood", scenario.scenario)
            assertEquals(true, scenario.isRadiant)
            assertEquals("1597", scenario.games)
        }
    }

    @Nested
    inner class OpenDotaResponsesService {

        @Test
        @Suppress("DEPRECATION")
        fun `getExplorer returns the rows of the query`() = runTest {
            val result = respond("explorer", "/explorer") { getExplorer("select 1") }.jsonObject

            assertEquals(3, result.getValue("rowCount").jsonPrimitive.int)
            assertEquals(3, result.getValue("rows").jsonArray.size)
        }

        @Test
        fun `queryExplorer maps the rows and the columns of the query`() = runTest {
            val result = respond("explorer", "/explorer", json = OpenDotaClient.DEFAULT_JSON) {
                queryExplorer("select 1")
            }

            assertEquals("SELECT", result.command)
            assertEquals(3L, result.rowCount)
            assertEquals(listOf(91, 33, 62), result.rows?.map { it.getValue("hero_id").jsonPrimitive.int })
            assertEquals(listOf("hero_id", "is_pick"), result.fields?.map { it.name })
            assertNull(result.err)
        }

        @Test
        fun `getMetadata leaves an absent banner null`() = runTest {
            val metadata = respond("metadata", "/metadata") { getMetadata() }

            assertNull(metadata.banner)
        }

        @Test
        fun `getMetadata maps the limits and the scenario parameters`() = runTest {
            val metadata = respond("metadata", "/metadata") { getMetadata() }

            assertEquals(3000L, metadata.freeCallLimit)
            assertEquals(60L, metadata.freeRateLimit)
            assertEquals(3000L, metadata.premRateLimit)
            assertEquals(false, metadata.isSubscriber)
            assertEquals(1400L, metadata.scenarios?.itemCost)
            assertEquals(listOf(900L, 1800L, 2700L, 3600L, 5400L), metadata.scenarios?.gameDurationBucket)
        }

        @Test
        fun `getDistributions maps the rank bins`() = runTest {
            val ranks = respond("distributions", "/distributions") { getDistributions() }.ranks

            assertEquals(listOf(8733L, 146071L), ranks?.rows?.map { it.cumulativeSum })
            assertEquals(8953184L, ranks?.sum?.count)
        }

        @Test
        @Suppress("DEPRECATION")
        fun `getHealth returns the usage of each service`() = runTest {
            val health = respond("health", "/health") { getHealth() }

            assertEquals(setOf("postgresUsage", "redisUsage"), health.jsonObject.keys)
        }

        @Test
        fun `getServiceHealth maps the usage of each service`() = runTest {
            val postgres = respond("health", "/health") { getServiceHealth() }.getValue("postgresUsage")

            assertEquals(166023649823L, postgres.metric)
            assertEquals(350000000000L, postgres.limit)
            assertEquals(1797739464L, postgres.timestamp)
        }

        @Test
        fun `getSchema maps the columns`() = runTest {
            val column = respond("schema", "/schema") { getSchema() }.first()

            assertEquals("rank_tier", column.tableName)
            assertEquals("account_id", column.columnName)
            assertEquals("bigint", column.dataType)
        }

        @Test
        fun `getConstants returns the requested resource`() = runTest {
            val lobbyTypes = respond("constants", "/constants/lobby_type") { getConstants("lobby_type") }.jsonObject

            assertEquals(
                "lobby_type_normal",
                lobbyTypes.getValue("0").jsonObject.getValue("name").jsonPrimitive.content,
            )
        }
    }
}
