package com.dansplugins.factionsystem.duel

import com.dansplugins.factionsystem.MedievalFactions
import com.dansplugins.factionsystem.failure.OptimisticLockingFailureException
import com.dansplugins.factionsystem.failure.ServiceFailureType
import com.dansplugins.factionsystem.player.MfPlayerId
import dev.forkhandles.result4k.Failure
import dev.forkhandles.result4k.Success
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.time.Instant
import java.util.logging.Logger

class MfDuelServiceTest {

    private lateinit var plugin: MedievalFactions
    private lateinit var duelRepo: MfDuelRepository
    private lateinit var duelInviteRepo: MfDuelInviteRepository

    private val alice = MfPlayerId("alice")
    private val bob = MfPlayerId("bob")
    private val carol = MfPlayerId("carol")

    @BeforeEach
    fun setUp() {
        plugin = mock(MedievalFactions::class.java)
        duelRepo = mock(MfDuelRepository::class.java)
        duelInviteRepo = mock(MfDuelInviteRepository::class.java)
        `when`(plugin.logger).thenReturn(mock(Logger::class.java))
        `when`(duelRepo.getDuels()).thenReturn(emptyList())
        `when`(duelInviteRepo.getInvites()).thenReturn(emptyList())
    }

    private fun service() = MfDuelService(plugin, duelRepo, duelInviteRepo)

    private fun duel(
        challenger: MfPlayerId,
        challenged: MfPlayerId,
        id: MfDuelId = MfDuelId.generate(),
        version: Int = 0
    ) = MfDuel(
        id = id,
        version = version,
        challengerId = challenger,
        challengedId = challenged,
        challengerHealth = 20.0,
        challengedHealth = 20.0,
        endTime = Instant.ofEpochSecond(1_700_000_000),
        challengerLocation = null,
        challengedLocation = null
    )

    @Test
    fun loadsDuelsAndInvitesFromRepositoriesOnConstruction() {
        val existingDuel = duel(alice, bob)
        val existingInvite = MfDuelInvite(alice, carol)
        `when`(duelRepo.getDuels()).thenReturn(listOf(existingDuel))
        `when`(duelInviteRepo.getInvites()).thenReturn(listOf(existingInvite))

        val service = service()

        assertEquals(listOf(existingDuel), service.duels)
        assertEquals(existingInvite, service.getInvite(alice, carol))
    }

    @Test
    fun getDuelByPlayerIdFindsDuelForChallengerAndChallenged() {
        val existingDuel = duel(alice, bob)
        `when`(duelRepo.getDuels()).thenReturn(listOf(existingDuel))

        val service = service()

        assertEquals(existingDuel, service.getDuel(alice))
        assertEquals(existingDuel, service.getDuel(bob))
        assertNull(service.getDuel(carol))
    }

    @Test
    fun getDuelByDuelIdReturnsCachedDuelOrNull() {
        val existingDuel = duel(alice, bob)
        `when`(duelRepo.getDuels()).thenReturn(listOf(existingDuel))

        val service = service()

        assertEquals(existingDuel, service.getDuel(existingDuel.id))
        assertNull(service.getDuel(MfDuelId("missing")))
    }

    @Test
    fun saveDuelCachesTheRepositoryResultRatherThanTheArgument() {
        val unsaved = duel(alice, bob, version = 0)
        val saved = unsaved.copy(version = 1)
        `when`(duelRepo.upsert(unsaved)).thenReturn(saved)
        val service = service()

        val result = service.save(unsaved)

        assertEquals(Success(saved), result)
        assertEquals(1, service.getDuel(unsaved.id)?.version)
        assertEquals(1, service.getDuel(alice)?.version)
    }

    @Test
    fun saveDuelMapsOptimisticLockingFailureToConflictAndLeavesCacheUntouched() {
        val unsaved = duel(alice, bob)
        // thenAnswer: Mockito rejects thenThrow for checked exceptions the Kotlin interface does not declare
        `when`(duelRepo.upsert(unsaved)).thenAnswer { throw OptimisticLockingFailureException("stale") }
        val service = service()

        val result = service.save(unsaved)

        assertTrue(result is Failure)
        assertEquals(ServiceFailureType.CONFLICT, (result as Failure).reason.type)
        assertNull(service.getDuel(unsaved.id))
    }

    @Test
    fun saveDuelMapsOtherExceptionsToGeneral() {
        val unsaved = duel(alice, bob)
        `when`(duelRepo.upsert(unsaved)).thenThrow(IllegalStateException("db down"))
        val service = service()

        val result = service.save(unsaved)

        assertTrue(result is Failure)
        val reason = (result as Failure).reason
        assertEquals(ServiceFailureType.GENERAL, reason.type)
        assertEquals("Service error: db down", reason.message)
    }

    @Test
    fun deleteDuelRemovesItFromRepositoryAndCache() {
        val existingDuel = duel(alice, bob)
        `when`(duelRepo.getDuels()).thenReturn(listOf(existingDuel))
        val service = service()

        val result = service.delete(existingDuel.id)

        assertTrue(result is Success)
        verify(duelRepo).delete(existingDuel.id)
        assertNull(service.getDuel(existingDuel.id))
        assertNull(service.getDuel(alice))
        assertTrue(service.duels.isEmpty())
    }

    @Test
    fun deleteDuelKeepsCachedDuelWhenRepositoryFails() {
        val existingDuel = duel(alice, bob)
        `when`(duelRepo.getDuels()).thenReturn(listOf(existingDuel))
        doThrow(IllegalStateException("db down")).`when`(duelRepo).delete(existingDuel.id)
        val service = service()

        val result = service.delete(existingDuel.id)

        assertTrue(result is Failure)
        assertEquals(ServiceFailureType.GENERAL, (result as Failure).reason.type)
        assertEquals(existingDuel, service.getDuel(existingDuel.id))
    }

    @Test
    fun inviteLookupsFilterByInviterAndInvitee() {
        val aliceToBob = MfDuelInvite(alice, bob)
        val aliceToCarol = MfDuelInvite(alice, carol)
        val carolToBob = MfDuelInvite(carol, bob)
        `when`(duelInviteRepo.getInvites()).thenReturn(listOf(aliceToBob, aliceToCarol, carolToBob))

        val service = service()

        assertEquals(aliceToBob, service.getInvite(alice, bob))
        assertNull(service.getInvite(bob, alice))
        assertEquals(listOf(aliceToBob, carolToBob), service.getInvitesByInvitee(bob))
        assertEquals(listOf(aliceToBob, aliceToCarol), service.getInvitesByInviter(alice))
        assertTrue(service.getInvitesByInviter(bob).isEmpty())
    }

    @Test
    fun saveInviteCachesTheSavedInvite() {
        val invite = MfDuelInvite(alice, bob)
        `when`(duelInviteRepo.upsert(invite)).thenReturn(invite)
        val service = service()

        val result = service.save(invite)

        assertEquals(Success(invite), result)
        assertEquals(invite, service.getInvite(alice, bob))
    }

    @Test
    fun saveInviteFailureDoesNotCacheTheInvite() {
        val invite = MfDuelInvite(alice, bob)
        `when`(duelInviteRepo.upsert(invite)).thenAnswer { throw OptimisticLockingFailureException("stale") }
        val service = service()

        val result = service.save(invite)

        assertTrue(result is Failure)
        assertEquals(ServiceFailureType.CONFLICT, (result as Failure).reason.type)
        assertNull(service.getInvite(alice, bob))
    }

    // Dans-Plugins/Medieval-Factions#2235: both repositories store one row per inviter/invitee pair,
    // so saving the same pair twice must leave one cached invite that getInvite can still find.
    @Test
    fun saveInviteTwiceForSamePairKeepsOneCachedInvite_issue2235() {
        val invite = MfDuelInvite(alice, bob)
        `when`(duelInviteRepo.upsert(invite)).thenReturn(invite)
        val service = service()

        service.save(invite)
        service.save(invite)

        assertEquals(invite, service.getInvite(alice, bob))
        assertEquals(listOf(invite), service.getInvitesByInvitee(bob))
        assertEquals(listOf(invite), service.getInvitesByInviter(alice))
    }

    @Test
    fun saveInviteForSamePairAfterLoadReplacesTheLoadedCopy() {
        val loaded = MfDuelInvite(alice, bob)
        val other = MfDuelInvite(alice, carol)
        `when`(duelInviteRepo.getInvites()).thenReturn(listOf(loaded, other))
        val resaved = MfDuelInvite(alice, bob)
        `when`(duelInviteRepo.upsert(resaved)).thenReturn(resaved)
        val service = service()

        service.save(resaved)

        assertEquals(resaved, service.getInvite(alice, bob))
        assertEquals(listOf(other, resaved), service.getInvitesByInviter(alice))
    }

    @Test
    fun deleteInviteRemovesOnlyTheMatchingPair() {
        val aliceToBob = MfDuelInvite(alice, bob)
        val bobToAlice = MfDuelInvite(bob, alice)
        `when`(duelInviteRepo.getInvites()).thenReturn(listOf(aliceToBob, bobToAlice))
        val service = service()

        val result = service.deleteInvite(alice, bob)

        assertTrue(result is Success)
        verify(duelInviteRepo).deleteInvite(alice, bob)
        assertNull(service.getInvite(alice, bob))
        assertEquals(bobToAlice, service.getInvite(bob, alice))
    }

    @Test
    fun deleteInviteKeepsCachedInviteWhenRepositoryFails() {
        val aliceToBob = MfDuelInvite(alice, bob)
        `when`(duelInviteRepo.getInvites()).thenReturn(listOf(aliceToBob))
        doThrow(IllegalStateException("db down")).`when`(duelInviteRepo).deleteInvite(alice, bob)
        val service = service()

        val result = service.deleteInvite(alice, bob)

        assertTrue(result is Failure)
        assertEquals(aliceToBob, service.getInvite(alice, bob))
    }
}
