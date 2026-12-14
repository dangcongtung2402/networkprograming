package com.dituvippro.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class GroupCallRegistryTest {

    @Test
    void startCreatesOneSessionAndAutoJoinsInitiator() {
        GroupCallRegistry registry = new GroupCallRegistry(1_000_000_000);

        GroupCallRegistry.StartResult first = registry.start(
                42, "Nhóm Java", 2, List.of(2, 9, 11));
        GroupCallRegistry.StartResult second = registry.start(
                42, "Nhóm Java", 2, List.of(2, 9, 11));

        assertTrue(first.created());
        assertFalse(second.created());
        assertEquals(1_000_000_000, first.session().getCallId());
        assertEquals(first.session().getCallId(), second.session().getCallId());
        assertEquals(List.of(2), first.session().getParticipantIds());
        assertEquals(Set.of(9, 11), first.invitedUserIds());
    }

    @Test
    void callCanWaitWithOnlyInitiator() {
        GroupCallRegistry registry = new GroupCallRegistry(100);
        GroupCallRegistry.StartResult result = registry.start(42, "Nhóm Java", 2, List.of(2));

        assertEquals(List.of(2), result.session().getParticipantIds());
        assertTrue(result.invitedUserIds().isEmpty());
        assertTrue(registry.find(100).isPresent());
    }

    @Test
    void userMissingFromAuthoritativeMemberSnapshotCannotStartCall() {
        GroupCallRegistry registry = new GroupCallRegistry(100);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> registry.start(42, "Nhóm Java", 9, List.of(2, 11)));

        assertEquals("Bạn không còn là thành viên của nhóm này.", error.getMessage());
        assertTrue(registry.find(100).isEmpty());
    }

    @Test
    void invitedMemberStartingExistingCallJoinsItInsteadOfCreatingAnother() {
        GroupCallRegistry registry = new GroupCallRegistry(100);
        registry.start(42, "Nhóm Java", 2, List.of(2, 9));

        GroupCallRegistry.StartResult result = registry.start(
                42, "Nhóm Java", 9, List.of(2, 9));

        assertFalse(result.created());
        assertEquals(100, result.session().getCallId());
        assertEquals(List.of(2, 9), result.session().getParticipantIds());
        assertTrue(result.invitedUserIds().isEmpty());
    }

    @Test
    void invitedMemberCanJoinButCannotJoinAfterRejecting() {
        GroupCallRegistry registry = new GroupCallRegistry(100);
        registry.start(42, "Nhóm Java", 2, List.of(2, 9, 11));

        GroupCallRegistry.SessionChange joined = registry.join(100, 9);
        assertEquals(List.of(2, 9), joined.session().getParticipantIds());

        registry.reject(100, 11);
        assertThrows(IllegalArgumentException.class, () -> registry.join(100, 11));
    }

    @Test
    void callerCanLeaveWithoutEndingForRemainingParticipant() {
        GroupCallRegistry registry = new GroupCallRegistry(100);
        registry.start(42, "Nhóm Java", 2, List.of(2, 9));
        registry.join(100, 9);

        GroupCallRegistry.SessionChange callerLeft = registry.leave(100, 2);
        assertFalse(callerLeft.ended());
        assertEquals(List.of(9), callerLeft.session().getParticipantIds());

        GroupCallRegistry.SessionChange lastLeft = registry.leave(100, 9);
        assertTrue(lastLeft.ended());
        assertTrue(registry.find(100).isEmpty());
    }

    @Test
    void kickedMemberIsRemovedFromInvitationAudioAndActiveParticipants() {
        GroupCallRegistry registry = new GroupCallRegistry(100);
        registry.start(42, "Nhóm Java", 2, List.of(2, 9, 11));
        registry.join(100, 9);
        registry.join(100, 11);

        assertEquals(Set.of(9, 11), registry.audioRecipients(100, 2));

        GroupCallRegistry.SessionChange removed = registry.removeMember(42, 9);
        assertFalse(removed.ended());
        assertEquals(Set.of(11), registry.audioRecipients(100, 2));
        assertTrue(registry.audioRecipients(100, 9).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> registry.join(100, 9));
    }

    @Test
    void disconnectRemovesUserAndEndsLastParticipantSession() {
        GroupCallRegistry registry = new GroupCallRegistry(100);
        registry.start(42, "Nhóm Java", 2, List.of(2, 9));

        List<GroupCallRegistry.SessionChange> changes = registry.disconnect(2);

        assertEquals(1, changes.size());
        assertTrue(changes.get(0).ended());
        assertTrue(registry.find(100).isEmpty());
    }

    @Test
    void simultaneousStartsProduceOneCallAndConcurrentRemovalIsSafe() throws Exception {
        GroupCallRegistry registry = new GroupCallRegistry(100);
        ExecutorService pool = Executors.newFixedThreadPool(3);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> first = pool.submit(() -> {
                start.await();
                return registry.start(42, "Nhóm Java", 2, List.of(2, 9)).session().getCallId();
            });
            Future<Integer> second = pool.submit(() -> {
                start.await();
                return registry.start(42, "Nhóm Java", 2, List.of(2, 9)).session().getCallId();
            });
            start.countDown();
            assertEquals(first.get(), second.get());

            registry.join(100, 9);
            CountDownLatch mutate = new CountDownLatch(1);
            Future<Set<Integer>> recipients = pool.submit(() -> {
                mutate.await();
                return registry.audioRecipients(100, 2);
            });
            Future<?> removal = pool.submit(() -> {
                mutate.await();
                registry.removeMember(42, 9);
                return null;
            });
            mutate.countDown();
            recipients.get();
            removal.get();
            assertFalse(registry.audioRecipients(100, 2).contains(9));
        } finally {
            pool.shutdownNow();
        }
    }
}
