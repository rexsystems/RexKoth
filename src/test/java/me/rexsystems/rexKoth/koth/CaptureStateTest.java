package me.rexsystems.rexKoth.koth;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptureStateTest {

    private static final UUID A = UUID.randomUUID();
    private static final UUID B = UUID.randomUUID();

    @Test
    void lonePlayerCapturesAfterTheFullTime() {
        CaptureState state = new CaptureState(3, true);
        assertEquals(CaptureState.Type.IDLE, state.tick(List.of()).type());
        assertEquals(CaptureState.Type.STARTED, state.tick(List.of(A)).type());
        assertEquals(2, state.secondsLeft());
        assertEquals(CaptureState.Type.PROGRESS, state.tick(List.of(A)).type());
        CaptureState.Update last = state.tick(List.of(A));
        assertEquals(CaptureState.Type.CAPTURED, last.type());
        assertEquals(A, last.capper());
        assertTrue(state.captured());
    }

    @Test
    void contestingPausesProgress() {
        CaptureState state = new CaptureState(5, true);
        state.tick(List.of(A));
        state.tick(List.of(A));
        assertEquals(CaptureState.Type.CONTESTED, state.tick(List.of(A, B)).type());
        assertEquals(CaptureState.Type.CONTESTED, state.tick(List.of(A, B)).type());
        assertEquals(2, state.progress());
        assertEquals(A, state.capper());
        assertEquals(CaptureState.Type.PROGRESS, state.tick(List.of(A)).type());
        assertEquals(3, state.progress());
    }

    @Test
    void leavingResetsWhenConfigured() {
        CaptureState state = new CaptureState(5, true);
        state.tick(List.of(A));
        state.tick(List.of(A));
        CaptureState.Update lost = state.tick(List.of());
        assertEquals(CaptureState.Type.LOST, lost.type());
        assertEquals(A, lost.previous());
        assertNull(state.capper());
        assertEquals(CaptureState.Type.STARTED, state.tick(List.of(A)).type());
        assertEquals(1, state.progress());
    }

    @Test
    void comingBackFirstKeepsTimeWhenResetIsOff() {
        CaptureState state = new CaptureState(5, false);
        state.tick(List.of(A));
        state.tick(List.of(A));
        state.tick(List.of());
        state.tick(List.of(A));
        assertEquals(3, state.progress());

        state.tick(List.of());
        assertEquals(CaptureState.Type.STARTED, state.tick(List.of(B)).type());
        assertEquals(1, state.progress());
    }

    @Test
    void capperPushedOutWhileOthersStayLoses() {
        CaptureState state = new CaptureState(5, true);
        state.tick(List.of(A));
        CaptureState.Update update = state.tick(List.of(B, UUID.randomUUID()));
        assertEquals(CaptureState.Type.LOST, update.type());
        assertEquals(A, update.previous());
        CaptureState.Update taken = state.tick(List.of(B));
        assertEquals(CaptureState.Type.STARTED, taken.type());
        assertEquals(B, taken.capper());
    }
}
