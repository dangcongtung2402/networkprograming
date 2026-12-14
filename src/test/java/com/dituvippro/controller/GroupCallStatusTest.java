package com.dituvippro.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GroupCallStatusTest {

    @Test
    void formatsWaitingConnectedAndParticipantLabels() {
        assertEquals("Đang chờ thành viên tham gia", GroupCallStatus.statusText(false, 0));
        assertEquals("Đang đàm thoại • 01:05", GroupCallStatus.statusText(true, 65));
        assertEquals("2 người tham gia", GroupCallStatus.participantText(2));
        assertEquals("3 người tham gia", GroupCallStatus.participantText(3));
    }
}
